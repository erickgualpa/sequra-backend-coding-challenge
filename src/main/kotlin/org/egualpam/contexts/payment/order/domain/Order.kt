package org.egualpam.contexts.payment.order.domain

import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Instant
import java.util.UUID

class Order private constructor(
  private val id: String,
  private val merchantId: UUID,
  private val amountInCents: MonetaryAmount,
  private val commissionFee: BigDecimal,
  private var disbursementId: UUID?,
  private val createdAt: Instant,
) {
  companion object {
    fun load(
      id: String,
      merchantId: UUID,
      amountInCents: BigInteger,
      commissionFee: BigDecimal,
      createdAt: Instant,
      disbursementId: UUID?
    ) = Order(
        id = id,
        merchantId = merchantId,
        amountInCents = MonetaryAmount(amountInCents),
        commissionFee = commissionFee,
        createdAt = createdAt,
        disbursementId = disbursementId,
    )

    fun create(
      id: String,
      merchantId: UUID,
      amount: String,
      createdAt: Instant
    ): Order {
      val amountInCents = MonetaryAmount.fromDecimalString(amount)

      val commissionFee = when {
        amountInCents.isGreaterThanOrEqualTo(MonetaryAmount.fromDecimalString("50"))
            && amountInCents.isLessThan(MonetaryAmount.fromDecimalString("300"))
          -> BigDecimal("0.95")

        amountInCents.isGreaterThanOrEqualTo(MonetaryAmount.fromDecimalString("300"))
          -> BigDecimal("0.85")

        else -> BigDecimal("1.00")
      }

      return Order(
          id = id,
          merchantId = merchantId,
          amountInCents = MonetaryAmount.fromDecimalString(amount),
          commissionFee = commissionFee,
          createdAt = createdAt,
          disbursementId = null,
      )
    }
  }

  fun assignDisbursement(disbursementId: UUID) {
    this.disbursementId = disbursementId
  }

  fun id() = id
  fun merchantId() = merchantId
  fun amountInCents() = amountInCents.value
  fun createdAt() = createdAt
  fun commissionFee() = commissionFee
  fun disbursementId() = disbursementId
}
