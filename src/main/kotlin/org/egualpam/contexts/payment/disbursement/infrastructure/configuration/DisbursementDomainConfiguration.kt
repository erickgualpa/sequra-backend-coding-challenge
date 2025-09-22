package org.egualpam.contexts.payment.disbursement.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulk
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class DisbursementDomainConfiguration {

  @Bean
  fun calculateDisbursementsInBulk(
    orderRepository: OrderRepository,
    disbursementRepository: DisbursementRepository,
    clock: Clock,
  ) = CalculateDisbursementsInBulk(
      orderRepository,
      disbursementRepository,
      clock,
  )
}
