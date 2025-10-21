package org.egualpam.contexts.payment.disbursement.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.disbursement.domain.PaymentDate
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.exceptions.OrderNotFound
import org.egualpam.contexts.payment.refund.domain.RefundCriteria
import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.egualpam.contexts.payment.refund.domain.exceptions.RefundsNotFound
import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import java.time.Clock
import java.time.Instant
import java.util.UUID

class CalculateRefundDisbursementsInBulk(
  private val refundRepository: RefundRepository,
  private val orderRepository: OrderRepository,
  private val disbursementRepository: DisbursementRepository,
  private val clock: Clock
) {
  fun execute(command: CalculateRefundDisbursementsInBulkCommand) {
    val merchantId = command.merchantId
    val merchantDisbursementFrequency =
        MerchantDisbursementFrequency.from(command.merchantDisbursementFrequency)

    val refundsByPaymentDate = command.refunds
        .map { it.id }.toSet()
        .let { refundIds ->
          val criteria = RefundCriteria(ids = refundIds)
          val refunds = refundRepository.find(criteria)

          val refundIdsFound = refunds.map { it.id() }.toSet()
          val missingRefundIds = refundIds.minus(refundIdsFound)
          if (missingRefundIds.isNotEmpty()) {
            throw RefundsNotFound(missingRefundIds)
          }

          refunds
        }
        .groupBy { refund ->
          val refundCreatedAt = refund.createdAt()
          val orderId = refund.orderId()

          val order = orderRepository
              .find(criteria = OrderCriteria(ids = setOf(orderId)))
              .firstOrNull() ?: throw OrderNotFound(refund.orderId())

          val orderDisbursementId = order.disbursementId() ?: TODO("Order disbursement id is null")
          val disbursement =
              disbursementRepository.find(orderDisbursementId) ?: TODO("Disbursement not found")

          if (disbursement.cutOff().isAfter(refundCreatedAt)) {
            disbursement.paymentDate()
          } else {
            PaymentDate.from(
                transactionCreatedAt = refund.createdAt(),
                merchantDisbursementFrequency = merchantDisbursementFrequency,
                merchantLiveOn = command.merchantLiveOn,
                clock = clock,
            ).value
          }
        }

    refundsByPaymentDate.forEach { (paymentDate, refunds) ->
      val disbursementId = Disbursement.generateId(merchantId, paymentDate)
      val disbursement = disbursementRepository.find(disbursementId) ?: Disbursement.create(
          id = disbursementId,
          merchantId = merchantId,
          paymentDate = paymentDate,
          createdAt = clock.instant(),
      )

      val orderIds = refunds.map { it.orderId() }.toSet()
      val orderCriteria = OrderCriteria(ids = orderIds)
      val orders = orderRepository.find(orderCriteria)

      refunds.forEach { refund ->
        val orderId = refund.orderId()
        // TODO: Check this second searching of orders
        val order = orders.find { it.id() == orderId } ?: throw OrderNotFound(orderId)

        val orderAmount = order.amountInCents()
        val refundAmount = refund.amountInCents()

        val updatedOrderAmount = MonetaryAmount(orderAmount - refundAmount)
        val updatedOrderCommissionFee = Order.computeCommissionFee(updatedOrderAmount)
        val updatedOrderCommissionFeeAmount =
            updatedOrderAmount.percentageOf(updatedOrderCommissionFee)
        val updatedOrderAmountWithoutCommissionFee =
            updatedOrderAmount.subtract(updatedOrderCommissionFeeAmount)

        val merchantAmountDifference =
            order.amountWithoutCommissionFee() - updatedOrderAmountWithoutCommissionFee.value
        val commissionFeeDifference =
            order.commissionFeeAmountInCents() - updatedOrderCommissionFeeAmount.value

        disbursement.subtractMerchantAmount(merchantAmountDifference)
        disbursement.subtractCommissionFeeAmount(commissionFeeDifference)

        refund.assignDisbursement(disbursementId)
      }

      disbursementRepository.save(disbursement)
      refundRepository.save(refunds)
    }
  }
}

data class CalculateRefundDisbursementsInBulkCommand(
  val merchantId: UUID,
  val merchantLiveOn: Instant,
  val merchantDisbursementFrequency: String,
  val refunds: Set<Refund>,
) {
  data class Refund(
    val id: UUID,
    val createdAt: Instant
  )
}
