package org.egualpam.contexts.payment.shared.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulk
import org.egualpam.contexts.payment.e2e.helper.MerchantTestRepository
import org.egualpam.contexts.payment.e2e.helper.OrderTestRepository
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.test.web.servlet.MockMvc
import org.testcontainers.containers.PostgreSQLContainer

@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
@Import(MerchantTestRepository::class, OrderTestRepository::class)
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
  protected lateinit var mockMvc: MockMvc

  @Autowired
  protected lateinit var merchantTestRepository: MerchantTestRepository

  @Autowired
  protected lateinit var orderTestRepository: OrderTestRepository

  @MockitoSpyBean
  protected lateinit var calculateDisbursementsInBulk: CalculateDisbursementsInBulk

  @BeforeEach
  fun setUp() {
    merchantTestRepository.clear()
  }
}
