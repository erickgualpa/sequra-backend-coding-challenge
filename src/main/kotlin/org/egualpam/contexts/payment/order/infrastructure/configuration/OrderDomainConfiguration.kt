package org.egualpam.contexts.payment.order.infrastructure.configuration

import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class OrderDomainConfiguration {

  @Bean
  fun createOrder(
    repository: OrderRepository,
    clock: Clock
  ) = CreateOrder(repository, clock)
}
