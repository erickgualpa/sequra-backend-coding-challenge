package org.egualpam.contexts.payment.merchant.domain

import java.math.BigInteger
import java.time.Instant
import java.util.UUID

class Merchant private constructor(
  private val id: UUID,
  private val reference: String,
  private val email: String,
  private val liveOn: Instant,
  private val disbursementFrequency: MerchantDisbursementFrequency,
  private val minimumMonthlyFeeInCents: BigInteger,
  private val createdAt: Instant
) {

  companion object {

    private const val PRECISION_DIGITS = 2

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
        minimumMonthlyFeeInCents,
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
          minimumMonthlyFeeInCents = scaledToCents(minimumMonthlyFee),
          createdAt = createdAt,
      )
    }

    private fun scaledToCents(value: String): BigInteger =
        value.toBigDecimal().movePointRight(PRECISION_DIGITS).toBigInteger()
  }

  fun id() = id
  fun reference() = reference
  fun email() = email
  fun liveOn() = liveOn
  fun disbursementFrequency() = disbursementFrequency
  fun minimumMonthlyFeeInCents() = minimumMonthlyFeeInCents
  fun createdAt() = createdAt
}
