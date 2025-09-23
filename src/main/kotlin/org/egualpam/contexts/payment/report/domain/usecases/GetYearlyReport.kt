package org.egualpam.contexts.payment.report.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.DisbursementCriteria
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository

class GetYearlyReport(
  private val disbursementRepository: DisbursementRepository
) {
  fun execute(query: GetYearlyReportQuery): YearlyReportDto {
    val criteria = DisbursementCriteria(query.year)
    val disbursements = disbursementRepository.find(criteria).size
    return YearlyReportDto(query.year, disbursements)
  }
}

data class GetYearlyReportQuery(
  val year: Int
)

data class YearlyReportDto(
  val year: Int,
  val disbursements: Int
)
