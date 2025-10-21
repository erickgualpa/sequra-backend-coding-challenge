package org.egualpam.contexts.payment.refund.domain

import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import java.math.BigInteger
import java.time.Instant
import java.util.UUID

class Refund private constructor(
  private val id: UUID,
  private val orderId: String,
  private var disbursementId: UUID?,
  private val amountInCents: MonetaryAmount,
  private val merchantAmountDiffInCents: MonetaryAmount,
  private val commissionFeeAmountDiffInCents: MonetaryAmount,
  private val createdAt: Instant
) {

  companion object {
    fun load(
      id: UUID,
      orderId: String,
      disbursementId: UUID?,
      amountInCents: BigInteger,
      merchantAmountDiffInCents: BigInteger,
      commissionFeeAmountDiffInCents: BigInteger,
      createdAt: Instant
    ) = Refund(
        id = id,
        orderId = orderId,
        disbursementId = disbursementId,
        amountInCents = MonetaryAmount(amountInCents),
        createdAt = createdAt,
        merchantAmountDiffInCents = MonetaryAmount(merchantAmountDiffInCents),
        commissionFeeAmountDiffInCents = MonetaryAmount(commissionFeeAmountDiffInCents),
    )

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
          merchantAmountDiffInCents = MonetaryAmount(BigInteger.ZERO),
          commissionFeeAmountDiffInCents = MonetaryAmount(BigInteger.ZERO),
      )
    }

    fun createV2(
      id: UUID,
      orderId: String,
      orderAmount: BigInteger,
      orderCommissionFee: BigInteger,
      amount: String,
      createdAt: Instant,
    ): Refund {
      val refundAmountInCents = MonetaryAmount.fromDecimalString(amount)

      val orderAmountInCents = MonetaryAmount(orderAmount)
      val orderCommissionFeeAmountInCents = MonetaryAmount(orderCommissionFee)
      val orderAmountWithoutCommissionFeeInCents =
          orderAmountInCents.subtract(orderCommissionFeeAmountInCents)

      val updatedOrderAmount = orderAmountInCents.subtract(refundAmountInCents)
      val updatedOrderCommissionFee = Order.computeCommissionFee(updatedOrderAmount)
      val updatedOrderCommissionFeeAmount =
          updatedOrderAmount.percentageOf(updatedOrderCommissionFee)
      val updatedOrderAmountWithoutCommissionFee =
          updatedOrderAmount.subtract(updatedOrderCommissionFeeAmount)

      val merchantAmountDiffAmountInCents =
          orderAmountWithoutCommissionFeeInCents.subtract(updatedOrderAmountWithoutCommissionFee)
      val commissionFeeDiffAmountInCents =
          orderCommissionFeeAmountInCents.subtract(updatedOrderCommissionFeeAmount)

      return Refund(
          id = id,
          orderId = orderId,
          disbursementId = null,
          amountInCents = refundAmountInCents,
          createdAt = createdAt,
          merchantAmountDiffInCents = merchantAmountDiffAmountInCents,
          commissionFeeAmountDiffInCents = commissionFeeDiffAmountInCents,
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
  fun merchantAmountDiffInCents() = merchantAmountDiffInCents.value
  fun commissionFeeAmountDiffInCents() = commissionFeeAmountDiffInCents.value
  fun createdAt() = createdAt
}
