package org.egualpam.contexts.payment.e2e

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.util.UUID.randomUUID

class CreateRefundFeature : AbstractIntegrationTest() {

  @Test
  fun `create refund`() {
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

    orderTestRepository.createOrder(
        id = orderId,
        merchantId = merchantId,
        amount = orderAmount,
        createdAt = orderCreatedAt,
    )

    // STEP 3 -> Create refund
    val refundId = randomUUID()
    val refundAmount = "50.00"
    val refundCreatedAt = "2025-01-01"

    val request =
        """
        {
          "id": "$refundId",
          "orderId": "$orderId",
          "amount": "$refundAmount",
          "createdAt": "$refundCreatedAt"
        }
        """.trimIndent()

    mockMvc
        .perform(
            put("/v1/refunds")
                .contentType("application/json")
                .content(request),
        )
        .andExpect(status().isNoContent())

    // STEP 4 -> Check refund was created
    val persistedRefund = refundTestRepository.find(refundId)
    assertThat(persistedRefund)
        .isNotNull
        .satisfies(
            {
              assertThat(it["order_id"]).isEqualTo(orderId)
              assertThat(it["amount_in_cents"]).isEqualTo(5000L)
              assertThat(it["merchant_amount_diff_in_cents"]).isEqualTo(4953L)
              assertThat(it["commission_fee_amount_diff_in_cents"]).isEqualTo(47L)
            },
        )
  }

  @ValueSource(strings = ["-50.00", "50,00"])
  @ParameterizedTest
  fun `return bad request when refunds amount is invalid`(refundAmount: String) {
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

    orderTestRepository.createOrder(
        id = orderId,
        merchantId = merchantId,
        amount = orderAmount,
        createdAt = orderCreatedAt,
    )

    // STEP 3 -> Create invalid refund
    val refundId = randomUUID().toString()

    val request =
        """
        {
          "id": "$refundId",
          "orderId": "$orderId",
          "amount": "$refundAmount"
        }
        """.trimIndent()

    mockMvc
        .perform(
            put("/v1/refunds")
                .contentType("application/json")
                .content(request),
        )
        .andExpect(status().isBadRequest())
  }

  @Test
  fun `retry create refund`() {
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

    orderTestRepository.createOrder(
        id = orderId,
        merchantId = merchantId,
        amount = orderAmount,
        createdAt = orderCreatedAt,
    )

    // STEP 3 -> Create refund
    val refundId = randomUUID().toString()
    val refundAmount = "100.00"

    val request =
        """
        {
          "id": "$refundId",
          "orderId": "$orderId",
          "amount": "$refundAmount"
        }
        """.trimIndent()

    mockMvc
        .perform(
            put("/v1/refunds")
                .contentType("application/json")
                .content(request),
        )
        .andExpect(status().isNoContent())


    // STEP 4 -> Retry create refund
    mockMvc
        .perform(
            put("/v1/refunds")
                .contentType("application/json")
                .content(request),
        )
        .andExpect(status().isNoContent())
  }
}
