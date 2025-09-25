package org.egualpam.contexts.payment.report.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementCriteria
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.merchant.domain.exceptions.MerchantNotFound
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.report.domain.exceptions.InvalidReportRequested
import java.math.BigInteger
import java.time.Clock
import java.time.ZoneOffset.UTC
import java.util.UUID

// TODO: Consider review naming on this class
class GetAuditedYearlyReport(
  private val merchantRepository: MerchantRepository,
  private val disbursementRepository: DisbursementRepository,
  private val orderRepository: OrderRepository,
  private val clock: Clock
) {

  companion object {
    private const val FIRST_MONTH_OF_YEAR = 1
    private const val LAST_MONTH_OF_YEAR = 12
  }

  fun execute(query: GetAuditedYearlyReportQuery): AuditedYearlyReportDto {
    val year = query.year
    val currentDateTime = clock.instant().atOffset(UTC)

    if (year > currentDateTime.year) {
      throw InvalidReportRequested()
    }

    val disbursementCriteria = DisbursementCriteria(year)
    val disbursements = disbursementRepository.find(disbursementCriteria)

    var amountDisbursedInCents = BigInteger.ZERO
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
        val orderCriteria = OrderCriteria(disbursementId = disbursement.id())
        val orders = orderRepository.find(orderCriteria)

        orders.forEach { order ->
          val orderAmountInCents = order.amountInCents()
          val orderFeeAmountInCents = order.commissionFeeAmountInCents()
          val orderAmountWithoutFeeInCents = order.amountWithoutCommissionFee()

          feesAmountInCents = feesAmountInCents.add(orderFeeAmountInCents)

          amountDisbursedInCents = amountDisbursedInCents.add(orderAmountInCents)
          accumulatedFeesAmountInCents = accumulatedFeesAmountInCents.add(orderFeeAmountInCents)
          amountDisbursedWithoutFeesInCents = amountDisbursedWithoutFeesInCents.add(
              orderAmountWithoutFeeInCents,
          )
        }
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

    return AuditedYearlyReportDto(
        year = year,
        disbursementCount = disbursements.size,
        amountDisbursedInCents = amountDisbursedInCents,
        amountDisbursedWithoutFeesInCents = amountDisbursedWithoutFeesInCents,
        feesAmountInCents = feesAmountInCents,
        monthlyFeesChargedCount = monthlyFeesChargedCount,
        monthlyFeesChargedAmountInCents = monthlyFeesChargedAmountInCents,
    )
  }
}

data class GetAuditedYearlyReportQuery(
  val year: Int
)

data class AuditedYearlyReportDto(
  val year: Int,
  val disbursementCount: Int,
  val amountDisbursedInCents: BigInteger,
  val amountDisbursedWithoutFeesInCents: BigInteger,
  val feesAmountInCents: BigInteger,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmountInCents: BigInteger,
)
