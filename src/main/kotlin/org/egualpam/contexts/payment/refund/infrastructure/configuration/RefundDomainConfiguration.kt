package org.egualpam.contexts.payment.refund.infrastructure.configuration

import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.egualpam.contexts.payment.refund.domain.usecases.CreateRefund
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class RefundDomainConfiguration {

  @Bean
  fun createRefund(
    refundRepository: RefundRepository,
    clock: Clock,
  ) = CreateRefund(refundRepository, clock)
}
