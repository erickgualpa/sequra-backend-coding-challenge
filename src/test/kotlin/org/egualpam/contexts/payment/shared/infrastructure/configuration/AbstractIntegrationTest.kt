package org.egualpam.contexts.payment.shared.infrastructure.configuration

import org.egualpam.contexts.payment.e2e.helper.MerchantTestRepository
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.testcontainers.containers.PostgreSQLContainer

@ActiveProfiles("integration-test")
@Import(MerchantTestRepository::class)
@SpringBootTest(classes = [App::class], webEnvironment = RANDOM_PORT)
abstract class AbstractIntegrationTest {

  companion object {
    @ServiceConnection
    private val postgreSQLContainer = PostgreSQLContainer("postgres:17")
  }

  init {
    postgreSQLContainer.start()
  }

  @Autowired
  protected lateinit var merchantTestRepository: MerchantTestRepository

  @BeforeEach
  fun setUp() {
    merchantTestRepository.clear()
  }
}
