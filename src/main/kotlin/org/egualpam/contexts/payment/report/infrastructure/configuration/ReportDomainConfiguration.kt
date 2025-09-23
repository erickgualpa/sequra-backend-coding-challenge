package org.egualpam.contexts.payment.report.infrastructure.configuration

import org.egualpam.contexts.payment.report.domain.usecases.GetYearlyReport
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ReportDomainConfiguration {

  @Bean
  fun getYearlyReport() = GetYearlyReport()
}
