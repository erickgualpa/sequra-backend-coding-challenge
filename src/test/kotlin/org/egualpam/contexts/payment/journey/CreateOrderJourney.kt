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
import java.time.DayOfWeek.MONDAY
import java.time.Instant
import java.time.ZoneOffset.UTC
import java.util.UUID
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

    // STEP 3 -> Check order has disbursement assigned
    var disbursementId: UUID? = null
    await().atMost(5, SECONDS).untilAsserted {
      disbursementId = orderTestRepository.find(orderId)?.get("disbursement_id") as UUID?
      assertNotNull(disbursementId)
    }

    // STEP 4 -> Validate disbursement details
    val disbursement = disbursementTestRepository.find(disbursementId!!)
    assertThat(disbursement).satisfies(
        {
          assertThat(it["merchant_id"]).isEqualTo(merchantId)

          val paymentDate = it["payment_date"] as Timestamp
          val expectedPaymentDate = Instant.parse("2025-01-06T08:00:00Z")
          assertThat(paymentDate.toInstant()).isEqualTo(expectedPaymentDate)

          val actualPaymentDayOfWeek = paymentDate.toInstant().atOffset(UTC).dayOfWeek
          assertThat(actualPaymentDayOfWeek).isEqualTo(MONDAY)

          assertThat(it["merchant_amount"]).isEqualTo(9905L)
          assertThat(it["commission_fee_amount"]).isEqualTo(95L)
        },
    )
  }

  @Test
  fun `disbursement is assigned on multiple orders matching disbursement payment date`() {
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

    // STEP 2 -> Create multiple orders
    val ordersIds = setOf(
        randomUUID().toString(),
        randomUUID().toString(),
        randomUUID().toString(),
        randomUUID().toString(),
        randomUUID().toString(),
    )
    val orderAmount = "100.00"
    val orderCreatedAt = "2025-02-04"

    ordersIds.forEach { orderId ->
      createOrder(orderId, merchantId, orderAmount, orderCreatedAt)
    }

    // STEP 3 -> Check all orders have the same disbursement assigned
    await().atMost(5, SECONDS).untilAsserted {
      val disbursementIds = mutableSetOf<UUID>()

      ordersIds.forEach { orderId ->
        val disbursementId = orderTestRepository.find(orderId)?.get("disbursement_id")
        assertNotNull(disbursementId)
        disbursementIds.add(disbursementId as UUID)
      }

      assertThat(disbursementIds).hasSize(1)
    }
  }

  private fun createOrder(
    orderId: String,
    merchantId: UUID?,
    orderAmount: String,
    orderCreatedAt: String
  ) {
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
  }
}
