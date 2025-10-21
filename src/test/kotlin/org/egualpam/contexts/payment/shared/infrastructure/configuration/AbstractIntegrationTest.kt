package org.egualpam.contexts.payment.shared.infrastructure.configuration

import org.egualpam.contexts.payment.shared.infrastructure.helper.DisbursementTestRepository
import org.egualpam.contexts.payment.shared.infrastructure.helper.MerchantTestRepository
import org.egualpam.contexts.payment.shared.infrastructure.helper.OrderTestRepository
import org.egualpam.contexts.payment.shared.infrastructure.helper.RefundTestRepository
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.testcontainers.containers.PostgreSQLContainer
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@TestConfiguration
class ClockTestConfiguration {

  companion object {
    private const val DEFAULT_CURRENT_DATE = "2025-09-20T00:00:00.00Z"
  }

  @Primary
  @Bean
  fun clock(): Clock {
    val default = Instant.parse(DEFAULT_CURRENT_DATE)
    return Clock.fixed(default, ZoneId.of("UTC"))
  }
}

@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
@Import(
    MerchantTestRepository::class,
    OrderTestRepository::class,
    DisbursementTestRepository::class,
    RefundTestRepository::class,
)
@SpringBootTest(
    classes = [
      App::class,
      ClockTestConfiguration::class,
    ],
    webEnvironment = RANDOM_PORT,
)
abstract class AbstractIntegrationTest {

  companion object {
    @ServiceConnection
    private val postgreSQLContainer = PostgreSQLContainer("postgres:17")
  }

  init {
    postgreSQLContainer.start()
  }

  @Autowired
  protected lateinit var mockMvc: MockMvc

  @Autowired
  protected lateinit var merchantTestRepository: MerchantTestRepository

  @Autowired
  protected lateinit var orderTestRepository: OrderTestRepository

  @Autowired
  protected lateinit var disbursementTestRepository: DisbursementTestRepository

  @Autowired
  protected lateinit var refundTestRepository: RefundTestRepository

  @BeforeEach
  fun setUp() {
    merchantTestRepository.clear()
  }
}
