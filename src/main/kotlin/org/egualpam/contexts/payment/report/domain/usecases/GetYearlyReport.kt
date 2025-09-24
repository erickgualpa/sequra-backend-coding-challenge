package org.egualpam.contexts.payment.report.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementCriteria
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.Merchant
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.merchant.domain.exceptions.MerchantNotFound
import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.report.domain.exceptions.InvalidReportRequested
import java.math.BigInteger
import java.math.RoundingMode
import java.time.Clock
import java.time.ZoneOffset.UTC
import java.util.UUID

// TODO: Consider review naming on this class
class GetYearlyReport(
  private val merchantRepository: MerchantRepository,
  private val disbursementRepository: DisbursementRepository,
  private val orderRepository: OrderRepository,
  private val clock: Clock
) {
  fun execute(query: GetYearlyReportQuery): YearlyReportDto {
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
        else 12

    val disbursementsByMerchantAndMonth =
        mutableMapOf<Pair<UUID, Int>, MutableList<Disbursement>>()

    (1..lastEvaluatedMonth).forEach { month ->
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
        val orderCriteria = OrderCriteria(disbursement.id())
        val orders = orderRepository.find(orderCriteria)

        orders.forEach { order ->
          val orderAmountInCents = order.amountInCents()
          val orderFeeAmountInCents = order.feeAmountInCents()

          amountDisbursedInCents = amountDisbursedInCents.add(orderAmountInCents)
          accumulatedFeesAmountInCents = accumulatedFeesAmountInCents.add(orderFeeAmountInCents)

          val amountWithoutFeeInCents = orderAmountInCents.subtract(orderFeeAmountInCents)
          amountDisbursedWithoutFeesInCents =
              amountDisbursedWithoutFeesInCents.add(amountWithoutFeeInCents)

          feesAmountInCents = feesAmountInCents.add(orderFeeAmountInCents)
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

    return YearlyReportDto(
        year = year,
        disbursements = disbursements.size,
        amountDisbursedInCents = amountDisbursedInCents,
        amountDisbursedWithoutFeesInCents = amountDisbursedWithoutFeesInCents,
        feesAmountInCents = feesAmountInCents,
        monthlyFeesChargedCount = monthlyFeesChargedCount,
        monthlyFeesChargedAmountInCents = monthlyFeesChargedAmountInCents,
    )
  }

  // TODO: Replace this workaround by actual handling of this value from Merchant entity
  private fun Merchant.minimumMonthlyFeeInCents(): BigInteger {
    return this.minimumMonthlyFee().movePointRight(2).toBigInteger()
  }

  private fun Order.feeAmountInCents(): BigInteger {
    val orderAmountInCents = this.amountInCents()
    val orderFeeAmountRaw = orderAmountInCents.toBigDecimal().multiply(
        this.commissionFee().movePointLeft(2),
    )
    return orderFeeAmountRaw
        .setScale(0, RoundingMode.HALF_UP)
        .toBigInteger()
  }
}

data class GetYearlyReportQuery(
  val year: Int
)

data class YearlyReportDto(
  val year: Int,
  val disbursements: Int,
  val amountDisbursedInCents: BigInteger,
  val amountDisbursedWithoutFeesInCents: BigInteger,
  val feesAmountInCents: BigInteger,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmountInCents: BigInteger,
)
