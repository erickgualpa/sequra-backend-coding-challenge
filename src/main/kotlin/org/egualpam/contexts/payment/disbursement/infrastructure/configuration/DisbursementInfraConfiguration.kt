package org.egualpam.contexts.payment.disbursement.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateOrderDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateRefundDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.infrastructure.JdbcDisbursementRepository
import org.egualpam.contexts.payment.disbursement.infrastructure.scheduling.CalculateOrderDisbursementsInBulkTask
import org.egualpam.contexts.payment.disbursement.infrastructure.scheduling.CalculateRefundDisbursementsInBulkTask
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.transaction.support.TransactionTemplate

@Configuration
@EnableScheduling
class DisbursementInfraConfiguration {

  @Bean
  fun disbursementRepository(
    jdbcTemplate: NamedParameterJdbcTemplate,
  ): DisbursementRepository = JdbcDisbursementRepository(jdbcTemplate)

  @Bean
  fun calculateOrderDisbursementsInBulkTask(
    @Value("\${tasks.calculate-disbursements-in-bulk.batch-size}") batchSize: Int,
    transactionTemplate: TransactionTemplate,
    jdbcTemplate: NamedParameterJdbcTemplate,
    calculateOrderDisbursementsInBulk: CalculateOrderDisbursementsInBulk,
  ) = CalculateOrderDisbursementsInBulkTask(
      batchSize,
      transactionTemplate,
      jdbcTemplate,
      calculateOrderDisbursementsInBulk,
  )

  @Bean
  fun calculateRefundDisbursementsInBulkTask(
    @Value("\${tasks.calculate-disbursements-in-bulk.batch-size}") batchSize: Int,
    transactionTemplate: TransactionTemplate,
    jdbcTemplate: NamedParameterJdbcTemplate,
    calculateRefundDisbursementsInBulk: CalculateRefundDisbursementsInBulk,
  ) = CalculateRefundDisbursementsInBulkTask(
      batchSize, transactionTemplate, jdbcTemplate, calculateRefundDisbursementsInBulk,
  )
}
