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

class GetYearlyReport(
  private val merchantRepository: MerchantRepository,
  private val disbursementRepository: DisbursementRepository,
  private val orderRepository: OrderRepository,
  private val clock: Clock
) {

  companion object {
    private const val FIRST_MONTH_OF_YEAR = 1
    private const val LAST_MONTH_OF_YEAR = 12
  }

  fun execute(query: GetYearlyReportQuery): YearlyReportDto {
    val audited = query.audited
    val year = query.year
    val currentDateTime = clock.instant().atOffset(UTC)

    if (year > currentDateTime.year) {
      throw InvalidReportRequested()
    }

    var amount = BigInteger.ZERO
    var merchantAmount = BigInteger.ZERO
    var commissionFeesAmount = BigInteger.ZERO

    var monthlyFeesChargedCount = 0
    var monthlyFeesChargedAmount = BigInteger.ZERO

    val disbursementsByMerchantAndMonth = mutableMapOf<Pair<UUID, Int>, MutableList<Disbursement>>()

    val disbursementCriteria = DisbursementCriteria(year)
    val disbursements = disbursementRepository.find(disbursementCriteria)

    val cutoffMonth =
        if (year == currentDateTime.year) currentDateTime.monthValue.minus(1)
        else LAST_MONTH_OF_YEAR

    disbursements
        .groupBy { it.merchantId() }
        .forEach { (merchantId, merchantDisbursements) ->
          (FIRST_MONTH_OF_YEAR..cutoffMonth)
              .forEach { month ->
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

      val disbursementTotals =
          if (audited) getAuditedDisbursementTotals(disbursementsIndexed)
          else disbursementsIndexed.map {
            DisbursementTotals(
                amount = it.amount(),
                merchantAmount = it.merchantAmount(),
                commissionFeesAmount = it.commissionFeeAmount(),
            )
          }

      val sumOfAmount = disbursementTotals.sumOf { it.amount ?: BigInteger.ZERO }
      val sumOfMerchantAmount = disbursementTotals.sumOf { it.merchantAmount }
      val sumOfCommissionFeesAmount = disbursementTotals.sumOf { it.commissionFeesAmount }

      amount = amount.add(sumOfAmount)
      merchantAmount = merchantAmount.add(sumOfMerchantAmount)
      commissionFeesAmount = commissionFeesAmount.add(sumOfCommissionFeesAmount)

      if (sumOfCommissionFeesAmount < merchantMinimumMonthlyFee) {
        monthlyFeesChargedCount++
        val remainingAmountToMinimum = merchantMinimumMonthlyFee.subtract(sumOfCommissionFeesAmount)
        monthlyFeesChargedAmount = monthlyFeesChargedAmount.add(remainingAmountToMinimum)
      }
    }

    return YearlyReportDto(
        year = year,
        disbursementCount = disbursements.size,
        amount = amount,
        merchantAmount = merchantAmount,
        commissionFeesAmount = commissionFeesAmount,
        monthlyFeesChargedCount = monthlyFeesChargedCount,
        monthlyFeesChargedAmount = monthlyFeesChargedAmount,
    )
  }

  private fun getAuditedDisbursementTotals(
    disbursements: List<Disbursement>
  ): List<DisbursementTotals> =
      disbursements.map { disbursement ->
        val orderCriteria = OrderCriteria(disbursementId = disbursement.id())
        val orders = orderRepository.find(orderCriteria)
        DisbursementTotals(
            amount = orders.sumOf { it.amountInCents() },
            merchantAmount = orders.sumOf { it.amountWithoutCommissionFee() },
            commissionFeesAmount = orders.sumOf { it.commissionFeeAmountInCents() },
        )
      }
}

data class GetYearlyReportQuery(
  val audited: Boolean,
  val year: Int
)

data class DisbursementTotals(
  val amount: BigInteger?,
  val merchantAmount: BigInteger,
  val commissionFeesAmount: BigInteger,
)

data class YearlyReportDto(
  val year: Int,
  val disbursementCount: Int,
  val amount: BigInteger,
  val merchantAmount: BigInteger,
  val commissionFeesAmount: BigInteger,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmount: BigInteger,
)
