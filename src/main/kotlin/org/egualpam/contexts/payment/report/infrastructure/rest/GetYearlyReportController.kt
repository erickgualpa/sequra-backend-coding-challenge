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
    val response = YearlyReportResponse(
        report.year,
        report.disbursements,
    )
    return ok().body(response)
  }
}

data class YearlyReportResponse(val year: Int, val disbursements: Int)
