package org.egualpam.contexts.payment.disbursement.domain

import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import java.math.BigInteger
import java.time.Instant
import java.time.temporal.ChronoUnit.HOURS
import java.util.UUID

class Disbursement private constructor(
  private val id: UUID,
  private val merchantId: UUID,
  private val paymentDate: Instant,
  private var merchantAmount: MonetaryAmount,
  private var commissionFeeAmount: MonetaryAmount,
  private val createdAt: Instant
) {

  companion object {
    fun generateId(merchantId: UUID, paymentDate: Instant): UUID =
        UUID.nameUUIDFromBytes(
            "${merchantId}__${paymentDate}".toByteArray(),
        )

    fun load(
      id: UUID,
      merchantId: UUID,
      paymentDate: Instant,
      merchantAmount: BigInteger,
      commissionFeeAmount: BigInteger,
      createdAt: Instant
    ) = Disbursement(
        id,
        merchantId,
        paymentDate,
        MonetaryAmount(merchantAmount),
        MonetaryAmount(commissionFeeAmount),
        createdAt,
    )

    fun create(
      id: UUID,
      merchantId: UUID,
      paymentDate: Instant,
      createdAt: Instant
    ) = Disbursement(
        id = id,
        merchantId = merchantId,
        paymentDate = paymentDate,
        commissionFeeAmount = MonetaryAmount(BigInteger.ZERO),
        merchantAmount = MonetaryAmount(BigInteger.ZERO),
        createdAt = createdAt,
    )
  }

  fun addMerchantAmount(amount: BigInteger) {
    this.merchantAmount = this.merchantAmount.value.add(amount).let { MonetaryAmount(it) }
  }

  fun subtractMerchantAmount(amount: BigInteger) {
    this.merchantAmount = this.merchantAmount.value.subtract(amount).let { MonetaryAmount(it) }
  }

  fun addCommissionFeeAmount(amount: BigInteger) {
    this.commissionFeeAmount = this.commissionFeeAmount.value.add(amount).let { MonetaryAmount(it) }
  }

  fun subtractCommissionFeeAmount(amount: BigInteger) {
    this.commissionFeeAmount =
        this.commissionFeeAmount.value.subtract(amount).let { MonetaryAmount(it) }
  }

  fun id() = id
  fun merchantId() = merchantId
  fun paymentDate() = paymentDate
  fun cutOff(): Instant = paymentDate.minus(PaymentDate.DISBURSEMENT_CUT_OFF_OFFSET.toLong(), HOURS)
  fun amount(): BigInteger = merchantAmount.value.add(commissionFeeAmount.value)
  fun merchantAmount() = merchantAmount.value
  fun commissionFeeAmount() = commissionFeeAmount.value
  fun createdAt() = createdAt
}
