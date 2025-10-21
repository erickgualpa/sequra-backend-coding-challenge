package org.egualpam.contexts.payment.refund.domain.usecases

import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.exceptions.OrderNotFound
import org.egualpam.contexts.payment.refund.domain.Refund
import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.egualpam.contexts.payment.shared.domain.isoLocalDateToUTC
import java.time.Clock
import java.util.UUID

class CreateRefund(
  private val refundRepository: RefundRepository,
  private val orderRepository: OrderRepository,
  private val clock: Clock
) {
  fun execute(command: CreateRefundCommand) {
    val orderId = command.orderId
    val createdAt = command.createdAt?.let { isoLocalDateToUTC(it) } ?: clock.instant()

    val order =
        orderRepository
            .find(criteria = OrderCriteria(ids = setOf(orderId)))
            .firstOrNull() ?: throw OrderNotFound(orderId)

    val refund = Refund.createV2(
        id = command.id,
        orderId = orderId,
        amount = command.amount,
        createdAt = createdAt,
        orderAmount = order.amountInCents(),
        orderCommissionFee = order.commissionFeeAmountInCents(),
    )

    refundRepository.save(refund)
  }
}

data class CreateRefundCommand(
  val id: UUID,
  val orderId: String,
  val amount: String,
  val createdAt: String?
)
