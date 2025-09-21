package org.egualpam.contexts.payment.shared.configuration

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.ActiveProfiles
import org.testcontainers.containers.PostgreSQLContainer

@ActiveProfiles("integration-test")
@SpringBootTest(classes = [App::class], webEnvironment = RANDOM_PORT)
abstract class AbstractIntegrationTest {

  companion object {
    @ServiceConnection
    private val postgreSQLContainer = PostgreSQLContainer("postgres:17")
  }

  init {
    postgreSQLContainer.start()
  }
}
