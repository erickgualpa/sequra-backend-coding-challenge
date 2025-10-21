package org.egualpam.contexts.payment.disbursement.domain

import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.DAYS

// TODO: Use this value object from other place or just move it into Disbursement domain entity
data class PaymentDate(val value: Instant) {

  companion object {

    private const val DISBURSEMENT_PAYMENT_HOUR = 8
    const val DISBURSEMENT_CUT_OFF_OFFSET = 1

    fun from(
      transactionCreatedAt: Instant,
      merchantDisbursementFrequency: MerchantDisbursementFrequency,
      merchantLiveOn: Instant,
      clock: Clock
    ): PaymentDate {
      var transactionCreatedAtUTC = transactionCreatedAt.dateTimeAtUTC()

      val cutOff =
          clock.instant()
              .dateTimeAtUTC().truncatedTo(DAYS)
              .withHour(DISBURSEMENT_PAYMENT_HOUR.minus(DISBURSEMENT_CUT_OFF_OFFSET))

      if (!transactionCreatedAtUTC.isBefore(cutOff)) {
        transactionCreatedAtUTC = transactionCreatedAtUTC.plusDays(1)
      }

      val paymentDate =
          if (merchantDisbursementFrequency.isWeekly()) {
            val paymentDayOfWeek = merchantLiveOn.dateTimeAtUTC().dayOfWeek
            transactionCreatedAtUTC.moveForwardUntilDayOfWeek(paymentDayOfWeek)
          } else transactionCreatedAtUTC

      return paymentDate
          .truncatedTo(DAYS)
          .withHour(DISBURSEMENT_PAYMENT_HOUR)
          .toInstant()
          .let { PaymentDate(it) }
    }

    private fun Instant.dateTimeAtUTC(): OffsetDateTime = atZone(UTC).toOffsetDateTime()

    private fun OffsetDateTime.moveForwardUntilDayOfWeek(target: DayOfWeek): OffsetDateTime {
      val daysToMove = (target.value - this.dayOfWeek.value + 7) % 7
      return this.plusDays(daysToMove.toLong())
    }
  }
}
