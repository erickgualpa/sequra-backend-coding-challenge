package org.egualpam.contexts.payment.report.infrastructure.rest

import io.swagger.v3.oas.annotations.tags.Tag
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

@Tag(name = "Get yearly report")
@RestController
@RequestMapping("/v1/reports/yearly")
class GetYearlyReportController(
  private val transactionTemplate: TransactionTemplate,
  private val getYearlyReport: GetYearlyReport,
) {

  @GetMapping
  fun getYearlyReport(
    @RequestParam year: Int,
    @RequestParam(required = false, defaultValue = "false") audited: Boolean,
  ): ResponseEntity<YearlyReportResponse> {
    val report = transactionTemplate.execute {
      val query = GetYearlyReportQuery(audited, year)
      getYearlyReport.execute(query)
    }!!

    val response = YearlyReportResponse(
        year = report.year,
        disbursementCount = report.disbursementCount,
        amount = MonetaryAmount.toDecimalString(report.amount),
        merchantAmount = MonetaryAmount.toDecimalString(report.merchantAmount),
        commissionFeesAmount = MonetaryAmount.toDecimalString(report.commissionFeesAmount),
        monthlyFeesChargedCount = report.monthlyFeesChargedCount,
        monthlyFeesChargedAmount = MonetaryAmount.toDecimalString(report.monthlyFeesChargedAmount),
    )

    return ok().body(response)
  }
}

data class YearlyReportResponse(
  val year: Int,
  val disbursementCount: Int,
  val amount: String,
  val merchantAmount: String,
  val commissionFeesAmount: String,
  val monthlyFeesChargedCount: Int,
  val monthlyFeesChargedAmount: String,
)
