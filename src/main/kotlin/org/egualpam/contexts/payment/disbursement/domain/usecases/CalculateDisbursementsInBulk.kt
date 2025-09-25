package org.egualpam.contexts.payment.disbursement.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency.WEEKLY
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.exceptions.OrdersNotFound
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.DAYS
import java.util.UUID

class CalculateDisbursementsInBulk(
  private val orderRepository: OrderRepository,
  private val disbursementRepository: DisbursementRepository,
  private val clock: Clock
) {

  companion object {
    private const val DISBURSEMENT_CUT_OFF_HOUR = 7
    private const val DISBURSEMENT_PAYMENT_HOUR = 8
  }

  fun execute(command: CalculateDisbursementsInBulkCommand) {
    val merchantId = command.merchantId
    val merchantDisbursementFrequency =
        MerchantDisbursementFrequency.valueOf(command.merchantDisbursementFrequency)

    val cutOff =
        clock.instant()
            .dateTimeAtUTC().truncatedTo(DAYS).withHour(DISBURSEMENT_CUT_OFF_HOUR)

    val ordersByPaymentDate = command.orders.groupBy {
      var orderCreatedAt = it.createdAt.dateTimeAtUTC()

      if (!orderCreatedAt.isBefore(cutOff)) {
        orderCreatedAt = orderCreatedAt.plusDays(1)
      }

      val paymentDate =
          when (merchantDisbursementFrequency) {
            WEEKLY -> calculatePaymentDateGivenWeeklyFrequency(
                orderCreatedAt = orderCreatedAt,
                merchantLiveOn = command.merchantLiveOn.dateTimeAtUTC(),
            )

            else -> orderCreatedAt
          }

      paymentDate
          .truncatedTo(DAYS)
          .withHour(DISBURSEMENT_PAYMENT_HOUR).toInstant()
    }

    ordersByPaymentDate.forEach { (paymentDate, ordersIndexed) ->
      val disbursementId = Disbursement.generateId(merchantId, paymentDate)
      val disbursement = disbursementRepository.find(disbursementId)
        ?: Disbursement.create(
            id = disbursementId,
            merchantId = merchantId,
            paymentDate = paymentDate,
            createdAt = clock.instant(),
        )

      val orderIds = ordersIndexed.map { it.id }.toSet()

      val criteria = OrderCriteria(ids = orderIds)
      val orders = orderRepository.find(criteria)

      val orderIdsFound = orders.map { it.id() }.toSet()
      val missingOrderIds = orderIds.minus(orderIdsFound)
      if (missingOrderIds.isNotEmpty()) {
        throw OrdersNotFound(missingOrderIds)
      }

      orders.forEach {
        it.assignDisbursement(disbursementId)
      }

      val merchantAmount = orders.sumOf {
        it.amountWithoutCommissionFee()
      }
      val commissionFeeAmount = orders.sumOf {
        it.commissionFeeAmountInCents()
      }

      disbursement.addMerchantAmount(merchantAmount)
      disbursement.addCommissionFeeAmount(commissionFeeAmount)

      disbursementRepository.save(disbursement)
      orderRepository.save(orders)
    }
  }

  private fun calculatePaymentDateGivenWeeklyFrequency(
    orderCreatedAt: OffsetDateTime,
    merchantLiveOn: OffsetDateTime,
  ): OffsetDateTime {
    val paymentDayOfWeek = merchantLiveOn.dayOfWeek

    var paymentDate = orderCreatedAt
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
