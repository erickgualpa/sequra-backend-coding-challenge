package org.egualpam.contexts.payment.disbursement.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.disbursement.domain.PaymentDate
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.exceptions.OrdersNotFound
import java.time.Clock
import java.time.Instant
import java.util.UUID

// TODO: Rename this use case once refactored with common code from refunds processing
class CalculateOrderDisbursementsInBulk(
  private val orderRepository: OrderRepository,
  private val disbursementRepository: DisbursementRepository,
  private val clock: Clock
) {
  fun execute(command: CalculateDisbursementsInBulkCommand) {
    val merchantId = command.merchantId
    val merchantDisbursementFrequency =
        MerchantDisbursementFrequency.valueOf(command.merchantDisbursementFrequency)

    val ordersByPaymentDate = command.orders.groupBy { order ->
      PaymentDate.from(
          transactionCreatedAt = order.createdAt,
          merchantDisbursementFrequency = merchantDisbursementFrequency,
          merchantLiveOn = command.merchantLiveOn,
          clock = clock,
      ).value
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
}

data class CalculateDisbursementsInBulkCommand(
  val merchantId: UUID,
  val merchantLiveOn: Instant,
  val merchantDisbursementFrequency: String,
  val orders: Set<Order>,
) {
  data class Order(val id: String, val createdAt: Instant)
}
