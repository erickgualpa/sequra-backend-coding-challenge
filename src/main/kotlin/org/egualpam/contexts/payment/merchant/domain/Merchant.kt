package org.egualpam.contexts.payment.merchant.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
import java.util.UUID

class Merchant private constructor(
  private val id: UUID,
  private val reference: String,
  private val email: String,
  private val liveOn: Instant,
  private val disbursementFrequency: MerchantDisbursementFrequency,
  private val minimumMonthlyFee: BigDecimal,
  private val createdAt: Instant
) {

  companion object {
    fun load(
      id: UUID,
      reference: String,
      email: String,
      liveOn: Instant,
      disbursementFrequency: MerchantDisbursementFrequency,
      minimumMonthlyFee: BigDecimal,
      createdAt: Instant
    ) = Merchant(id, reference, email, liveOn, disbursementFrequency, minimumMonthlyFee, createdAt)

    fun create(
      id: UUID,
      reference: String,
      email: String,
      liveOn: String,
      disbursementFrequency: String,
      minimumMonthlyFee: String,
      createdAt: Instant
    ): Merchant {
      return Merchant(
          id = id,
          reference = reference,
          email = email,
          liveOn = mapLiveOn(liveOn),
          disbursementFrequency = MerchantDisbursementFrequency.from(disbursementFrequency),
          minimumMonthlyFee = minimumMonthlyFee.toBigDecimal(),
          createdAt = createdAt,
      )
    }

    private fun mapLiveOn(value: String) =
        LocalDate.parse(value, ISO_LOCAL_DATE)
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
  }

  fun id() = id
  fun reference() = reference
  fun email() = email
  fun liveOn() = liveOn
  fun disbursementFrequency() = disbursementFrequency
  fun minimumMonthlyFee() = minimumMonthlyFee
  fun createdAt() = createdAt
}
