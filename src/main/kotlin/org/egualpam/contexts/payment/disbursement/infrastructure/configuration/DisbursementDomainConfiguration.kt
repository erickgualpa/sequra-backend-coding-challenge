package org.egualpam.contexts.payment.disbursement.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulk
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class DisbursementDomainConfiguration {

  @Bean
  fun calculateDisbursementsInBulk() = CalculateDisbursementsInBulk()
}
