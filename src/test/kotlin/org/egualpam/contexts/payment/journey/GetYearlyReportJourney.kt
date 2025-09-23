package org.egualpam.contexts.payment.journey

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.math.BigDecimal
import java.util.UUID
import java.util.UUID.randomUUID
import java.util.concurrent.TimeUnit.SECONDS

class GetYearlyReportJourney : AbstractIntegrationTest() {

  @Test
  fun `yearly report is returned from the disbursements calculated`() {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-07-10", // Wednesday
        disbursementFrequency = "WEEKLY",
        minimumMonthlyFee = "0.0",
    )

    // STEP 2 -> Create multiple orders with different disbursements
    val orders = mapOf(
        randomUUID().toString() to "2025-01-01",
        randomUUID().toString() to "2025-02-02",
        randomUUID().toString() to "2025-03-15",
        randomUUID().toString() to "2025-04-15",
        randomUUID().toString() to "2025-05-10",
        randomUUID().toString() to "2025-06-10",
    )
    val orderAmount = "333.33"

    orders.forEach { (orderId, orderCreatedAt) ->
      createOrder(orderId, merchantId, orderAmount, orderCreatedAt)
    }

    // STEP 3 -> Check all orders have its disbursement assigned
    await().atMost(5, SECONDS).untilAsserted {
      orders.forEach { (orderId, _) ->
        val order = orderTestRepository.find(orderId)
        val disbursementId = order?.get("disbursement_id")
        val commissionFee = order?.get("commission_fee") as BigDecimal?
        assertNotNull(disbursementId)
        assertThat(commissionFee).isEqualTo(BigDecimal("0.85"))
      }
    }

    // STEP 4 -> Get yearly report
    val response =
        """
        {
          "year": 2025,
          "disbursements": 6,
          "amountDisbursed": "1999.98",
          "amountDisbursedWithoutFees": "1983.00",
          "feesAmount": "16.98"
        }
        """.trimIndent()
    mockMvc
        .perform(
            get("/v1/reports/yearly").queryParam("year", "2025")
                .accept("application/json"),
        )
        .andExpect(status().isOk())
        .andExpect(content().json(response))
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
