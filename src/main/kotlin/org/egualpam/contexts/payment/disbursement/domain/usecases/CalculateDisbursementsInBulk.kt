package org.egualpam.contexts.payment.disbursement.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency.WEEKLY
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.exceptions.OrderNotFound
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset.UTC
import java.util.UUID

class CalculateDisbursementsInBulk(
  private val orderRepository: OrderRepository,
  private val disbursementRepository: DisbursementRepository,
  private val clock: Clock
) {

  companion object {
    private const val DISBURSEMENT_PAYMENT_HOUR = 8
  }

  fun execute(command: CalculateDisbursementsInBulkCommand) {
    val merchantId = command.merchantId
    val merchantDisbursementFrequency =
        MerchantDisbursementFrequency.valueOf(command.merchantDisbursementFrequency)

    val orderIdsByPaymentDate = mutableMapOf<Instant, Set<String>>()

    command.orders.forEach {
      val paymentDate =
          when (merchantDisbursementFrequency) {
            WEEKLY -> calculatePaymentDateGivenWeeklyFrequency(
                orderCreatedAt = it.createdAt,
                merchantLiveOn = command.merchantLiveOn,
            )

            else -> it.createdAt.dateTimeAtUTC()
          }

      val paymentDateTime = paymentDate.withHour(DISBURSEMENT_PAYMENT_HOUR).toInstant()

      orderIdsByPaymentDate.compute(paymentDateTime) { _, orderIds ->
        orderIds?.plus(it.id) ?: setOf(it.id)
      }
    }

    orderIdsByPaymentDate.forEach { (paymentDate, orderIds) ->
      val disbursementId = Disbursement.generateId(merchantId, paymentDate)

      if (!disbursementRepository.exists(disbursementId)) {
        val disbursement = Disbursement.create(
            id = disbursementId,
            merchantId = merchantId,
            paymentDate = paymentDate,
            createdAt = clock.instant(),
        )
        disbursementRepository.save(disbursement)
      }

      val orders = orderIds.map { orderId ->
        // TODO: Consider allowing find multiple orders at once
        val order = orderRepository.find(orderId) ?: throw OrderNotFound(orderId)
        order.assignDisbursement(disbursementId)
        order
      }

      orderRepository.save(orders)
    }
  }

  private fun calculatePaymentDateGivenWeeklyFrequency(
    orderCreatedAt: Instant,
    merchantLiveOn: Instant
  ): OffsetDateTime {
    val paymentDayOfWeek = merchantLiveOn.dateTimeAtUTC().dayOfWeek

    var paymentDate = orderCreatedAt.dateTimeAtUTC()
    while (!paymentDate.dayOfWeek.equals(paymentDayOfWeek)) {
      paymentDate = paymentDate.plusDays(1)
    }

    return paymentDate
  }

  fun Instant.dateTimeAtUTC(): OffsetDateTime = atZone(UTC).toOffsetDateTime()
}

data class CalculateDisbursementsInBulkCommand(
  val merchantId: UUID,
  val merchantLiveOn: Instant,
  val merchantDisbursementFrequency: String,
  val orders: Set<Order>,
) {
  data class Order(val id: String, val createdAt: Instant)
}
