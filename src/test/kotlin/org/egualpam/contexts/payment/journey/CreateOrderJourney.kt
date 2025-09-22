package org.egualpam.contexts.payment.journey

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulkCommand
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.atLeastOnce
import org.mockito.kotlin.verify
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.util.UUID.randomUUID
import java.util.concurrent.TimeUnit.SECONDS

class CreateOrderJourney : AbstractIntegrationTest() {

  @Test
  fun `disbursement is assigned after order is created`() {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-01-01",
        disbursementFrequency = "WEEKLY",
        minimumMonthlyFee = "0.0",
    )

    // STEP 2 -> Create order
    val orderId = randomUUID().toString()
    val orderAmount = "100.00"
    val orderCreatedAt = "2025-01-01"

    val request =
        """
        {
          "id": "$orderId",
          "merchantId": "$merchantId",
          "amount": "$orderAmount",
          "createdAt": "$orderCreatedAt"
        }
        """.trimIndent()

    mockMvc
        .perform(
            put("/v1/orders")
                .contentType("application/json")
                .content(request),
        )
        .andExpect(status().isNoContent())

    // STEP 3 -> Check order has disbursement assigned
    await().atMost(5, SECONDS).untilAsserted {
      /*val disbursementId = orderTestRepository.find(orderId)?.get("disbursement_id")
      assertNotNull(disbursementId)*/
      argumentCaptor<CalculateDisbursementsInBulkCommand> {
        verify(calculateDisbursementsInBulk, atLeastOnce()).execute(capture())
        assertThat(firstValue.merchantId).isEqualTo(merchantId)
        assertThat(firstValue.merchantLiveOn.toString()).isEqualTo("2024-01-01T00:00:00Z")
        assertThat(firstValue.merchantDisbursementFrequency).isEqualTo("WEEKLY")

        assertThat(firstValue.orders).hasSize(1).first().satisfies(
            {
              assertThat(it.id).isEqualTo(orderId)
              assertThat(it.createdAt.toString()).isEqualTo("2025-01-01T00:00:00Z")
            },
        )
      }
    }
  }
}
