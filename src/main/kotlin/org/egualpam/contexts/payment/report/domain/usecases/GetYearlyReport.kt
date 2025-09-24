package org.egualpam.contexts.payment.report.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementCriteria
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.merchant.domain.exceptions.MerchantNotFound
import org.egualpam.contexts.payment.report.domain.exceptions.InvalidReportRequested
import java.math.BigInteger
import java.time.Clock
import java.time.ZoneOffset.UTC
import java.util.UUID

// TODO: Compare with GetAuditedYearlyReport and check what can be merged
class GetYearlyReport(
  private val merchantRepository: MerchantRepository,
  private val disbursementRepository: DisbursementRepository,
  private val clock: Clock
) {

  companion object {
    private const val FIRST_MONTH_OF_YEAR = 1
    private const val LAST_MONTH_OF_YEAR = 12
  }

  fun execute(query: GetYearlyReportQuery): YearlyReportDto {
    val year = query.year
    val currentDateTime = clock.instant().atOffset(UTC)

    if (year > currentDateTime.year) {
      throw InvalidReportRequested()
    }

    val disbursementCriteria = DisbursementCriteria(year)
    val disbursements = disbursementRepository.find(disbursementCriteria)

    var amountDisbursedWithoutFeesInCents = BigInteger.ZERO
    var feesAmountInCents = BigInteger.ZERO

    var monthlyFeesChargedCount = 0
    var monthlyFeesChargedAmountInCents = BigInteger.ZERO

    val lastEvaluatedMonth =
        if (year == currentDateTime.year) currentDateTime.monthValue.minus(1)
        else LAST_MONTH_OF_YEAR

    val disbursementsByMerchantAndMonth =
        mutableMapOf<Pair<UUID, Int>, MutableList<Disbursement>>()

    (FIRST_MONTH_OF_YEAR..lastEvaluatedMonth).forEach { month ->
      disbursements
          .groupBy { it.merchantId() }
          .forEach { (merchantId, merchantDisbursements) ->
            val key = Pair(merchantId, month)
            val disbursementsMatchingMonth = merchantDisbursements.filter {
              it.paymentDate().atOffset(UTC).monthValue == month
            }
            disbursementsByMerchantAndMonth
                .getOrPut(key) { mutableListOf() }
                .addAll(disbursementsMatchingMonth)
          }
    }

    disbursementsByMerchantAndMonth.forEach { (merchantAndMonth, disbursementsIndexed) ->
      val merchantId = merchantAndMonth.first
      val merchant = merchantRepository.find(merchantId) ?: throw MerchantNotFound(merchantId)

      val merchantMinimumMonthlyFee = merchant.minimumMonthlyFeeInCents()

      var accumulatedFeesAmountInCents = BigInteger.ZERO

      disbursementsIndexed.forEach { disbursement ->
        val disbursementMerchantAmount = disbursement.merchantAmount()
        val disbursementCommissionFeeAmount = disbursement.commissionFeeAmount()

        amountDisbursedWithoutFeesInCents =
            amountDisbursedWithoutFeesInCents.add(disbursementMerchantAmount)

        feesAmountInCents = feesAmountInCents.add(disbursementCommissionFeeAmount)
        accumulatedFeesAmountInCents =
            accumulatedFeesAmountInCents.add(disbursementCommissionFeeAmount)
      }

      if (accumulatedFeesAmountInCents < merchantMinimumMonthlyFee) {
        monthlyFeesChargedCount++
        // Calculate the amount left to reach the minimum monthly fee
        val remainingAmountToMinimum =
            merchantMinimumMonthlyFee.subtract(accumulatedFeesAmountInCents)
        monthlyFeesChargedAmountInCents =
            monthlyFeesChargedAmountInCents.add(remainingAmountToMinimum)
      }
    }

    return YearlyReportDto(
        year = year,
        amountDisbursedWithoutFeesInCents = amountDisbursedWithoutFeesInCents,
        feesAmountInCents = feesAmountInCents,
        monthlyFeesChargedCount = monthlyFeesChargedCount,
        monthlyFeesChargedAmountInCents = monthlyFeesChargedAmountInCents,
    )
  }
}

data class GetYearlyReportQuery(
  val year: Int
)

data class YearlyReportDto(
  val year: Int,
  val amountDisbursedWithoutFeesInCents: BigInteger,
  val feesAmountInCents: BigInteger,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmountInCents: BigInteger,
)
