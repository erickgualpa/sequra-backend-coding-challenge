package org.egualpam.contexts.payment.report.infrastructure.rest

import org.egualpam.contexts.payment.report.domain.usecases.GetAuditedYearlyReport
import org.egualpam.contexts.payment.report.domain.usecases.GetAuditedYearlyReportQuery
import org.egualpam.contexts.payment.report.domain.usecases.GetYearlyReport
import org.egualpam.contexts.payment.report.domain.usecases.GetYearlyReportQuery
import org.egualpam.contexts.payment.shared.domain.MonetaryAmount
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.ok
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/reports/yearly")
class GetYearlyReportController(
  private val transactionTemplate: TransactionTemplate,
  private val getAuditedYearlyReport: GetAuditedYearlyReport,
  private val getYearlyReport: GetYearlyReport
) {

  @GetMapping
  fun getYearlyReport(
    @RequestParam year: Int,
    @RequestParam(required = false, defaultValue = "false") audited: Boolean,
  ): ResponseEntity<YearlyReportResponse> {
    val response = if (audited) {
      val report = transactionTemplate.execute {
        val query = GetAuditedYearlyReportQuery(year)
        getAuditedYearlyReport.execute(query)
      }!!

      val amountDisbursed = MonetaryAmount.toDecimalString(report.amountDisbursedInCents)
      val amountDisbursedWithoutFees = MonetaryAmount.toDecimalString(
          report.amountDisbursedWithoutFeesInCents,
      )
      val feesAmount = MonetaryAmount.toDecimalString(report.feesAmountInCents)
      val monthlyFeesAmount = MonetaryAmount.toDecimalString(report.monthlyFeesChargedAmountInCents)

      YearlyReportResponse(
          year = report.year,
          disbursementCount = report.disbursementCount,
          amountDisbursed = amountDisbursed,
          amountDisbursedWithoutFees = amountDisbursedWithoutFees,
          feesAmount = feesAmount,
          monthlyFeesChargedCount = report.monthlyFeesChargedCount,
          monthlyFeesChargedAmount = monthlyFeesAmount,
      )
    } else {
      val report = transactionTemplate.execute {
        val query = GetYearlyReportQuery(year)
        getYearlyReport.execute(query)
      }!!

      val amountDisbursedWithoutFees = MonetaryAmount.toDecimalString(
          report.amountDisbursedWithoutFeesInCents,
      )
      val feesAmount = MonetaryAmount.toDecimalString(report.feesAmountInCents)
      val monthlyFeesAmount = MonetaryAmount.toDecimalString(report.monthlyFeesChargedAmountInCents)

      YearlyReportResponse(
          year = report.year,
          disbursementCount = null,
          amountDisbursed = null,
          amountDisbursedWithoutFees = amountDisbursedWithoutFees,
          feesAmount = feesAmount,
          monthlyFeesChargedCount = report.monthlyFeesChargedCount,
          monthlyFeesChargedAmount = monthlyFeesAmount,
      )
    }
    return ok().body(response)
  }
}

data class YearlyReportResponse(
  val year: Int,
  val disbursementCount: Int?,
  val amountDisbursed: String?,
  val amountDisbursedWithoutFees: String,
  val feesAmount: String,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmount: String,
)
