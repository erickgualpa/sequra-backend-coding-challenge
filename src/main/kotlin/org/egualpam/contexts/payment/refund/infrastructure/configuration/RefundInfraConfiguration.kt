package org.egualpam.contexts.payment.refund.infrastructure.configuration

import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.egualpam.contexts.payment.refund.infrastructure.JdbcRefundRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate

@Configuration
class RefundInfraConfiguration {

  @Bean
  fun refundRepository(
    jdbcTemplate: NamedParameterJdbcTemplate
  ): RefundRepository = JdbcRefundRepository(jdbcTemplate)
}
