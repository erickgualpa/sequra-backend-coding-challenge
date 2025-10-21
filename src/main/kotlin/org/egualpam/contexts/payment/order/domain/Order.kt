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
  private val commissionFeeAmountInCents: MonetaryAmount,
  private var disbursementId: UUID?,
  private val createdAt: Instant,
) {
  companion object {
    fun load(
      id: String,
      merchantId: UUID,
      amountInCents: BigInteger,
      commissionFee: BigDecimal,
      commissionFeeAmountInCents: BigInteger,
      createdAt: Instant,
      disbursementId: UUID?
    ) = Order(
        id = id,
        merchantId = merchantId,
        amountInCents = MonetaryAmount(amountInCents),
        commissionFee = commissionFee,
        commissionFeeAmountInCents = MonetaryAmount(commissionFeeAmountInCents),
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

      val commissionFee = computeCommissionFee(amountInCents)

      val commissionFeeAmountInCents = amountInCents.percentageOf(commissionFee)

      return Order(
          id = id,
          merchantId = merchantId,
          amountInCents = MonetaryAmount.fromDecimalString(amount),
          commissionFee = commissionFee,
          commissionFeeAmountInCents = commissionFeeAmountInCents,
          createdAt = createdAt,
          disbursementId = null,
      )
    }

    fun computeCommissionFee(amountInCents: MonetaryAmount) = when {
      amountInCents.isGreaterThanOrEqualTo(MonetaryAmount.fromDecimalString("50"))
          && amountInCents.isLessThan(MonetaryAmount.fromDecimalString("300"))
        -> BigDecimal("0.95")

      amountInCents.isGreaterThanOrEqualTo(MonetaryAmount.fromDecimalString("300"))
        -> BigDecimal("0.85")

      else -> BigDecimal("1.00")
    }
  }

  fun assignDisbursement(disbursementId: UUID) {
    this.disbursementId = disbursementId
  }

  fun id() = id
  fun merchantId() = merchantId
  fun amountInCents() = amountInCents.value
  fun commissionFee() = commissionFee
  fun commissionFeeAmountInCents() = commissionFeeAmountInCents.value
  fun amountWithoutCommissionFee() = amountInCents.subtract(commissionFeeAmountInCents).value
  fun disbursementId() = disbursementId
  fun createdAt() = createdAt
}
