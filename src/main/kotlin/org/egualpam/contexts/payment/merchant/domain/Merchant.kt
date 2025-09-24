package org.egualpam.contexts.payment.merchant.domain

import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import java.math.BigInteger
import java.time.Instant
import java.util.UUID

class Merchant private constructor(
  private val id: UUID,
  private val reference: String,
  private val email: String,
  private val liveOn: Instant,
  private val disbursementFrequency: MerchantDisbursementFrequency,
  private val minimumMonthlyFeeInCents: MonetaryAmount,
  private val createdAt: Instant
) {

  companion object {
    fun load(
      id: UUID,
      reference: String,
      email: String,
      liveOn: Instant,
      disbursementFrequency: MerchantDisbursementFrequency,
      minimumMonthlyFeeInCents: BigInteger,
      createdAt: Instant
    ) = Merchant(
        id,
        reference,
        email,
        liveOn,
        disbursementFrequency,
        MonetaryAmount(minimumMonthlyFeeInCents),
        createdAt,
    )

    fun create(
      id: UUID,
      reference: String,
      email: String,
      liveOn: Instant,
      disbursementFrequency: String,
      minimumMonthlyFee: String,
      createdAt: Instant
    ): Merchant {
      return Merchant(
          id = id,
          reference = reference,
          email = email,
          liveOn = liveOn,
          disbursementFrequency = MerchantDisbursementFrequency.from(disbursementFrequency),
          minimumMonthlyFeeInCents = MonetaryAmount.fromDecimalString(minimumMonthlyFee),
          createdAt = createdAt,
      )
    }
  }

  fun id() = id
  fun reference() = reference
  fun email() = email
  fun liveOn() = liveOn
  fun disbursementFrequency() = disbursementFrequency
  fun minimumMonthlyFeeInCents() = minimumMonthlyFeeInCents.value
  fun createdAt() = createdAt
}
