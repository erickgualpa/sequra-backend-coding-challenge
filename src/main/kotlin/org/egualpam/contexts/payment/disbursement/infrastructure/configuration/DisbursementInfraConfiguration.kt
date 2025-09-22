package org.egualpam.contexts.payment.disbursement.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.infrastructure.scheduling.CalculateDisbursementsInBulkTask
import org.slf4j.LoggerFactory.getLogger
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@Configuration
@EnableScheduling
class DisbursementInfraConfiguration {

  @Bean
  fun disbursementRepository(): DisbursementRepository = object : DisbursementRepository {

    private val logger = getLogger(this::class.java)

    override fun find(id: UUID): Disbursement? {
      return null
    }

    override fun save(disbursement: Disbursement) {
      logger.info("Saving disbursement $disbursement")
    }
  }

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
