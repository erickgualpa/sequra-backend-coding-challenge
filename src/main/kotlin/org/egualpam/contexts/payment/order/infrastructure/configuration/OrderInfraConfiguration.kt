package org.egualpam.contexts.payment.order.infrastructure.configuration

import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrder
import org.egualpam.contexts.payment.order.infrastructure.JdbcOrderRepository
import org.egualpam.contexts.payment.order.infrastructure.LoadOrdersSnapshot
import org.springframework.beans.factory.InitializingBean
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.DependsOn
import org.springframework.context.annotation.Profile
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate

@Configuration
class OrderInfraConfiguration {

  @Bean
  fun orderRepository(
    jdbcTemplate: NamedParameterJdbcTemplate,
  ): OrderRepository = JdbcOrderRepository(jdbcTemplate)

  @Bean
  @DependsOn("loadMerchantsSnapshot")
  @Profile("docker")
  fun loadOrdersSnapshot(
    @Value("\${snapshots.orders}") filename: String,
    transactionTemplate: TransactionTemplate,
    jdbcTemplate: NamedParameterJdbcTemplate,
    createOrder: CreateOrder
  ): InitializingBean = LoadOrdersSnapshot(
      filename,
      transactionTemplate,
      jdbcTemplate,
      createOrder,
  )
}
