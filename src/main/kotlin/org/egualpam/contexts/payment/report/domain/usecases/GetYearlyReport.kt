package org.egualpam.contexts.payment.report.domain.usecases

class GetYearlyReport {
  fun execute(query: GetYearlyReportQuery): YearlyReportDto {
    return YearlyReportDto(query.year, 0)
  }
}

data class GetYearlyReportQuery(
  val year: Int
)

data class YearlyReportDto(
  val year: Int,
  val disbursements: Int
)
