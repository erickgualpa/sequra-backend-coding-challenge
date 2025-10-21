package org.egualpam.contexts.payment.refund.domain.usecases

import org.egualpam.contexts.payment.refund.domain.Refund
import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.egualpam.contexts.payment.shared.domain.isoLocalDateToUTC
import java.time.Clock
import java.util.UUID

class CreateRefund(
  private val refundRepository: RefundRepository,
  private val clock: Clock
) {
  fun execute(command: CreateRefundCommand) {
    val createdAt = command.createdAt?.let { isoLocalDateToUTC(it) } ?: clock.instant()
    val refund = Refund.create(
        id = command.id,
        orderId = command.orderId,
        amount = command.amount,
        createdAt = createdAt,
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
