package org.egualpam.contexts.payment.report.infrastructure.rest

import org.egualpam.contexts.payment.report.domain.usecases.GetYearlyReport
import org.egualpam.contexts.payment.report.domain.usecases.GetYearlyReportQuery
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.ok
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigInteger

@RestController
@RequestMapping("/v1/reports/yearly")
class GetYearlyReportController(
  private val transactionTemplate: TransactionTemplate,
  private val getYearlyReport: GetYearlyReport
) {

  @GetMapping
  fun getYearlyReport(
    @RequestParam year: Int,
  ): ResponseEntity<YearlyReportResponse> {
    val report = transactionTemplate.execute {
      val query = GetYearlyReportQuery(year)
      getYearlyReport.execute(query)
    }!!

    val amountDisbursed = scaleToAmountWithTwoCents(report.amountDisbursedInCents)
    val amountDisbursedWithoutFees = scaleToAmountWithTwoCents(
        report.amountDisbursedWithoutFeesInCents,
    )
    val feesAmount = scaleToAmountWithTwoCents(report.feesAmountInCents)
    val monthlyFeesAmount = scaleToAmountWithTwoCents(report.monthlyFeesChargedAmountInCents)

    val response = YearlyReportResponse(
        year = report.year,
        disbursements = report.disbursements,
        amountDisbursed = amountDisbursed,
        amountDisbursedWithoutFees = amountDisbursedWithoutFees,
        feesAmount = feesAmount,
        monthlyFeesChargedCount = report.monthlyFeesChargedCount,
        monthlyFeesChargedAmount = monthlyFeesAmount,
    )

    return ok().body(response)
  }

  private fun scaleToAmountWithTwoCents(amount: BigInteger): String {
    return amount.toBigDecimal().movePointLeft(2).toString()
  }
}

data class YearlyReportResponse(
  val year: Int,
  val disbursements: Int,
  val amountDisbursed: String,
  val amountDisbursedWithoutFees: String,
  val feesAmount: String,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmount: String,
)
