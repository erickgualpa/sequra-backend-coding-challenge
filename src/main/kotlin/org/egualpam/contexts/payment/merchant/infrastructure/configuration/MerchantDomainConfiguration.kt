package org.egualpam.contexts.payment.merchant.infrastructure.configuration

import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchant
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class MerchantDomainConfiguration {

  @Bean
  fun createMerchant(
    repository: MerchantRepository,
    clock: Clock
  ) = CreateMerchant(repository, clock)
}
