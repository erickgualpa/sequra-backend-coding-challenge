package org.egualpam.contexts.payment.merchant.infrastructure.configuration

import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchant
import org.egualpam.contexts.payment.merchant.infrastructure.JdbcMerchantRepository
import org.egualpam.contexts.payment.merchant.infrastructure.LoadMerchantSnapshot
import org.springframework.beans.factory.InitializingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock

@Configuration
class MerchantInfraConfiguration {

  @Bean
  fun merchantRepository(
    jdbcTemplate: NamedParameterJdbcTemplate
  ): MerchantRepository = JdbcMerchantRepository(jdbcTemplate)

  @Bean("loadMerchantsSnapshot")
  @Profile("docker")
  fun loadMerchantsSnapshot(
    transactionTemplate: TransactionTemplate,
    createMerchant: CreateMerchant,
  ): InitializingBean = LoadMerchantSnapshot(transactionTemplate, createMerchant)

  @Bean
  fun clock(): Clock = Clock.systemUTC()
}
