package org.egualpam.contexts.payment.disbursement.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.infrastructure.scheduling.CalculateDisbursementsInBulkTask
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.transaction.support.TransactionTemplate

@Configuration
@EnableScheduling
class DisbursementInfraConfiguration {

  @Bean
  fun calculateDisbursementsInBulkTask(
    transactionTemplate: TransactionTemplate,
    jdbcTemplate: NamedParameterJdbcTemplate,
    calculateDisbursementsInBulk: CalculateDisbursementsInBulk,
  ) = CalculateDisbursementsInBulkTask(
      transactionTemplate,
      jdbcTemplate,
      calculateDisbursementsInBulk,
  )
}
