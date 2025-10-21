package org.egualpam.contexts.payment.journey

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import java.util.UUID.randomUUID
import java.util.concurrent.TimeUnit.SECONDS

class CreateRefundJourney : AbstractIntegrationTest() {

  @Test
  fun `disbursement is assigned after refund is created`() {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-01-01", // Monday
        disbursementFrequency = "WEEKLY",
        minimumMonthlyFee = "0.0",
    )

    // STEP 2 -> Create order
    val orderId = randomUUID().toString()
    val orderAmount = "100.00"
    val orderCreatedAt = "2025-01-01" // Wednesday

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

    // STEP 3 -> Create refund
    val refundId = randomUUID()
    val amount = "50.00"
    val createdAt = "2025-01-01"
    refundTestRepository.createRefund(
        refundId, orderId, amount, createdAt,
    )

    // STEP 4 -> Check refund has disbursement assigned
    var disbursementId: UUID? = null
    await().atMost(5, SECONDS).untilAsserted {
      disbursementId = refundTestRepository.find(refundId)?.get("disbursement_id") as UUID?
      assertNotNull(disbursementId)
    }

    // STEP 5 -> Validate disbursement details
    val disbursement = disbursementTestRepository.find(disbursementId!!)
    assertThat(disbursement).satisfies(
        {
          assertThat(it["merchant_id"]).isEqualTo(merchantId)

          val paymentDate = it["payment_date"] as Timestamp
          val expectedPaymentDate = Instant.parse("2025-01-06T08:00:00Z") // Monday
          assertThat(paymentDate.toInstant()).isEqualTo(expectedPaymentDate)

          assertThat(it["merchant_amount"]).isEqualTo(4952L)
          assertThat(it["commission_fee_amount"]).isEqualTo(48L)
        },
    )
  }

  @Test
  fun `next disbursement is assigned after refund is created when order disbursement is already processed`() {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-01-01", // Monday
        disbursementFrequency = "WEEKLY",
        minimumMonthlyFee = "0.0",
    )

    // STEP 2 -> Create order
    val orderId = randomUUID().toString()
    val orderAmount = "100.00"
    val orderCreatedAt = "2025-01-01" // Wednesday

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

    // STEP 3 -> Create refund
    val refundId = randomUUID()
    val amount = "50.00"
    val createdAt = "2025-01-08" // Wednesday
    refundTestRepository.createRefund(
        refundId, orderId, amount, createdAt,
    )

    // STEP 4 -> Check refund has disbursement assigned
    var disbursementId: UUID? = null
    await().atMost(5, SECONDS).untilAsserted {
      disbursementId = refundTestRepository.find(refundId)?.get("disbursement_id") as UUID?
      assertNotNull(disbursementId)
    }

    // STEP 5 -> Validate disbursement details
    val disbursement = disbursementTestRepository.find(disbursementId!!)
    assertThat(disbursement).satisfies(
        {
          val paymentDate = it["payment_date"] as Timestamp
          val expectedPaymentDate = Instant.parse("2025-01-13T08:00:00Z") // Monday
          assertThat(paymentDate.toInstant()).isEqualTo(expectedPaymentDate)

          assertThat(it["merchant_amount"]).isEqualTo(-4953L)
          assertThat(it["commission_fee_amount"]).isEqualTo(-47L)
        },
    )
  }
}
