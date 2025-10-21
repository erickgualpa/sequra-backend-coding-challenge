package org.egualpam.contexts.payment.refund.domain

import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import java.math.BigInteger
import java.time.Instant
import java.util.UUID

class Refund private constructor(
  private val id: UUID,
  private val orderId: String,
  private var disbursementId: UUID?,
  private val amountInCents: MonetaryAmount,
  private val createdAt: Instant
) {

  companion object {
    fun load(
      id: UUID,
      orderId: String,
      disbursementId: UUID?,
      amountInCents: BigInteger,
      createdAt: Instant
    ) = Refund(id, orderId, disbursementId, MonetaryAmount(amountInCents), createdAt)

    fun create(
      id: UUID,
      orderId: String,
      amount: String,
      createdAt: Instant
    ): Refund {
      val amountInCents = MonetaryAmount.fromDecimalString(amount)
      return Refund(
          id = id,
          orderId = orderId,
          disbursementId = null,
          amountInCents = amountInCents,
          createdAt = createdAt,
      )
    }
  }

  fun assignDisbursement(disbursementId: UUID) {
    this.disbursementId = disbursementId
  }

  fun id() = id
  fun orderId() = orderId
  fun disbursementId() = disbursementId
  fun amountInCents() = amountInCents.value
  fun createdAt() = createdAt
}
