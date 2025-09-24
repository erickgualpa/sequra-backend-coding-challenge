package org.egualpam.contexts.payment.shared.infrastructure.configuration

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class SharedInfraConfiguration {

  @Bean
  fun clock(): Clock = Clock.systemUTC()

  @Bean
  fun objectMapper(): ObjectMapper {
    return jacksonObjectMapper()
        .setSerializationInclusion(JsonInclude.Include.NON_NULL)
  }
}
