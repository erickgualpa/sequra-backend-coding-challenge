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

    // STEP 2 -> Create mixed orders that should fall into same disbursement
    val orderCreatedAt = "2025-02-04" // Tuesday, next Monday is 2025-02-10
    val orders = listOf(
        Triple(
            randomUUID().toString(),
            "40.00",
            40L to 3960L, // fee_amount: 40, merchant_amount: 3960
        ),
        Triple(
            randomUUID().toString(),
            "100.00",
            95L to 9905L, // fee_amount: 95, merchant_amount: 9905
        ),
        Triple(
            randomUUID().toString(),
            "350.00",
            298L to 34702L, // fee_amount: 298 (HALF_UP), merchant_amount: 34702
        ),
    )

    orders.forEach { (id, amount, _) ->
      createOrder(id, merchantId, amount, orderCreatedAt)
    }

    // STEP 3 -> All orders should have the same disbursement
    val disbursementIds = mutableSetOf<UUID>()
    await().atMost(5, SECONDS).untilAsserted {
      orders.forEach { (id, _, _) ->
        val found = orderTestRepository.find(id)?.get("disbursement_id") as UUID?
        assertNotNull(found)
        disbursementIds.add(found)
      }
      assertThat(disbursementIds).hasSize(1)
    }

    val disbursementId = disbursementIds.first()

    // STEP 4 -> Check disbursement amounts are aggregated correctly
    val disbursement = disbursementTestRepository.find(disbursementId)
    assertThat(disbursement).satisfies(
        {
          val paymentDate = it["payment_date"] as Timestamp
          val expectedPaymentDate = Instant.parse("2025-02-10T08:00:00Z")
          assertThat(paymentDate.toInstant()).isEqualTo(expectedPaymentDate)
          val actualPaymentDayOfWeek = paymentDate.toInstant().atOffset(UTC).dayOfWeek
          assertThat(actualPaymentDayOfWeek).isEqualTo(MONDAY)

          val expectedCommissionFeeAmount = 40L + 95L + 298L
          val expectedMerchantAmount = 3960L + 9905L + 34702L
          assertThat(it["commission_fee_amount"]).isEqualTo(expectedCommissionFeeAmount)
          assertThat(it["merchant_amount"]).isEqualTo(expectedMerchantAmount)
        },
    )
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
