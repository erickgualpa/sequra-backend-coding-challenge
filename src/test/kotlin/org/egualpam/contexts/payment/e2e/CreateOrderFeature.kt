package org.egualpam.contexts.payment.e2e

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.math.BigDecimal
import java.util.UUID.randomUUID

class CreateOrderFeature : AbstractIntegrationTest() {

  @Test
  fun `create order`() {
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


    // STEP 3 -> Check order was created
    val persistedOrder = orderTestRepository.find(orderId)
    assertNotNull(persistedOrder)
    assertThat(persistedOrder).satisfies(
        {
          assertThat(it["merchant_id"]).isEqualTo(merchantId)
          assertThat(it["amount_in_cents"]).isEqualTo(10000L)
          assertThat(it["commission_fee"]).isEqualTo(BigDecimal("0.95"))
          assertThat(it["commission_fee_amount_in_cents"]).isEqualTo(95L)
        },
    )
  }

  @ValueSource(strings = ["-50.00", "50,00"])
  @ParameterizedTest
  fun `return bad request when order amount is invalid`(orderAmount: String) {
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

    // STEP 2 -> Create invalid order
    val orderId = randomUUID().toString()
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
        .andExpect(status().isBadRequest())
  }

  @Test
  fun `retry create order`() {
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


    // STEP 3 -> Retry create order
    mockMvc
        .perform(
            put("/v1/orders")
                .contentType("application/json")
                .content(request),
        )
        .andExpect(status().isNoContent())
  }
}
