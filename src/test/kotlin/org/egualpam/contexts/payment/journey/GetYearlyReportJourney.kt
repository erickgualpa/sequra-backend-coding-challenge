package org.egualpam.contexts.payment.journey

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.math.BigDecimal
import java.util.UUID
import java.util.UUID.randomUUID
import java.util.concurrent.TimeUnit.SECONDS
import java.util.stream.Stream

class GetYearlyReportJourney : AbstractIntegrationTest() {

  companion object {
    @JvmStatic
    fun arguments(): Stream<Arguments> {
      // Disbursement Frequency, Audited
      return Stream.of(
          Arguments.of("DAILY", "true"),
          Arguments.of("DAILY", "false"),
          Arguments.of("WEEKLY", "true"),
          Arguments.of("WEEKLY", "false"),
      )
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = [true, false])
  fun `bad request is returned when year requested is greater than current year`(audited: Boolean) {
    mockMvc
        .perform(
            get("/v1/reports/yearly")
                .queryParam("audited", audited.toString())
                .queryParam("year", "2026")
                .accept("application/json"),
        )
        .andExpect(status().isBadRequest())
  }

  @ParameterizedTest
  @MethodSource("arguments")
  fun `yearly report is returned when orders belong to different disbursements`(
    disbursementFrequency: String,
    audited: String
  ) {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-07-10", // Wednesday
        disbursementFrequency = disbursementFrequency,
        minimumMonthlyFee = "3.5",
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
          "amountDisbursedWithoutFees": "1983.00",
          "feesAmount": "16.98",
          "monthlyFeesChargedCount": 8,
          "monthlyFeesChargedAmount": "11.02"
        }
        """.trimIndent()
    mockMvc
        .perform(
            get("/v1/reports/yearly")
                .queryParam("audited", audited)
                .queryParam("year", "2025")
                .accept("application/json"),
        )
        .andExpect(status().isOk())
        .andExpect(content().json(response))
  }

  @ParameterizedTest
  @MethodSource("arguments")
  fun `yearly report is returned when requested year has already ended`(
    disbursementFrequency: String,
    audited: String,
  ) {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2022-07-10", // Sunday
        disbursementFrequency = disbursementFrequency,
        minimumMonthlyFee = "3.5",
    )

    // STEP 2 -> Create multiple orders with different disbursements
    val orders = mapOf(
        randomUUID().toString() to "2024-02-02",
        randomUUID().toString() to "2024-03-15",
        randomUUID().toString() to "2024-04-15",
        randomUUID().toString() to "2024-05-10",
        randomUUID().toString() to "2024-06-10",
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
    // Expected calculation:
    // - 5 months with 3.5 - 2.83 = 0.67 missing fee, then 0.67 * 5 = 3.35 total missing fee
    // - 7 months with no disbursements, then 3.5 * 7 = 24.50 total missing fee
    // - Total missing fee: 3.35 + 24.50 = 27.85
    val response =
        """
        {
          "year": 2024,
          "amountDisbursedWithoutFees": "1652.50",
          "feesAmount": "14.15",
          "monthlyFeesChargedCount": 12,
          "monthlyFeesChargedAmount": "27.85"
        }
        """.trimIndent()
    mockMvc
        .perform(
            get("/v1/reports/yearly")
                .queryParam("audited", audited)
                .queryParam("year", "2024")
                .accept("application/json"),
        )
        .andExpect(status().isOk())
        .andExpect(content().json(response))
  }

  @ParameterizedTest
  @MethodSource("arguments")
  fun `yearly report is returned when orders belong to the same disbursement `(
    disbursementFrequency: String,
    audited: String,
  ) {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-07-10",
        disbursementFrequency = disbursementFrequency,
        minimumMonthlyFee = "5.0",
    )

    // STEP 2 -> Create multiple orders planned to the same disbursement
    val sameDayOrderIds = listOf(
        randomUUID().toString(),
        randomUUID().toString(),
        randomUUID().toString(),
    )
    val orderAmount = "100.00" // Each order is 100.00
    val orderDate = "2025-01-15"

    sameDayOrderIds.forEach { orderId ->
      createOrder(orderId, merchantId, orderAmount, orderDate)
    }

    // STEP 3 -> Create additional orders on different dates for comparison
    val otherOrderIds = listOf(
        randomUUID().toString(),
        randomUUID().toString(),
    )
    otherOrderIds.forEachIndexed { index, orderId ->
      val differentDate = "2025-02-${15 + index}"
      createOrder(orderId, merchantId, orderAmount, differentDate)
    }

    // STEP 4 -> Check all orders have its disbursement assigned
    await().atMost(5, SECONDS).untilAsserted {
      (sameDayOrderIds + otherOrderIds).forEach { orderId ->
        val order = orderTestRepository.find(orderId)
        val disbursementId = order?.get("disbursement_id")
        val commissionFee = order?.get("commission_fee") as BigDecimal?
        assertNotNull(disbursementId)
        assertThat(commissionFee).isEqualTo(BigDecimal("0.95"))
      }
    }

    // STEP 5 -> Verify that orders on the same day have the same disbursement_id
    val sameDayDisbursementIds = sameDayOrderIds.map { orderId ->
      val order = orderTestRepository.find(orderId)
      order?.get("disbursement_id") as UUID?
    }

    assertThat(sameDayDisbursementIds.distinct()).hasSize(1)

    // STEP 6 -> Get yearly report and verify calculations
    // Expected calculation:
    // - January single order fee: 100.00 * 0.95% = 0.95
    // - January total orders fee: 3 * 0.95 = 2.85
    // - February single order fee: 100.00 * 0.95% = 0.95
    // - February total orders fee: 2 * 0.95 = 1.9
    // - Monthly fee charge:
    //   - January: 5.00 - 2.85 = 2.15
    //   - February: 5.00 - 1.9 = 3.1
    //   - March: 5.00 - 0.00 = 5.00
    //   - April: 5.00 - 0.00 = 5.00
    //   - May: 5.00 - 0.00 = 5.00
    //   - June: 5.00 - 0.00 = 5.00
    //   - July: 5.00 - 0.00 = 5.00
    //   - August: 5.00 - 0.00 = 5.00
    val response =
        """
      {
        "year": 2025,
        "amountDisbursedWithoutFees": "495.25",
        "feesAmount": "4.75",
        "monthlyFeesChargedCount": 8,
        "monthlyFeesChargedAmount": "35.25"
      }
      """.trimIndent()

    mockMvc
        .perform(
            get("/v1/reports/yearly")
                .queryParam("audited", audited)
                .queryParam("year", "2025")
                .accept("application/json"),
        )
        .andExpect(status().isOk())
        .andExpect(content().json(response))
  }

  @ParameterizedTest
  @MethodSource("arguments")
  fun `yearly report is returned when merchant live_on year matches report year`(
    disbursementFrequency: String,
    audited: String,
  ) {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()

    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2024-07-10",
        disbursementFrequency = disbursementFrequency,
        minimumMonthlyFee = "5.0",
    )

    // STEP 2 -> Create multiple orders planned to the same disbursement
    val sameDayOrderIds = listOf(
        randomUUID().toString(),
        randomUUID().toString(),
        randomUUID().toString(),
    )
    val orderAmount = "100.00" // Each order is 100.00
    val orderDate = "2024-08-15"

    sameDayOrderIds.forEach { orderId ->
      createOrder(orderId, merchantId, orderAmount, orderDate)
    }

    // STEP 3 -> Create additional orders on different dates for comparison
    val otherOrderIds = listOf(
        randomUUID().toString(),
        randomUUID().toString(),
    )
    otherOrderIds.forEachIndexed { index, orderId ->
      val differentDate = "2024-09-${15 + index}"
      createOrder(orderId, merchantId, orderAmount, differentDate)
    }

    // STEP 4 -> Check all orders have its disbursement assigned
    await().atMost(5, SECONDS).untilAsserted {
      (sameDayOrderIds + otherOrderIds).forEach { orderId ->
        val order = orderTestRepository.find(orderId)
        val disbursementId = order?.get("disbursement_id")
        assertNotNull(disbursementId)
      }
    }

    // STEP 5 -> Get yearly report and verify calculations
    // Expected calculation:
    // - August single order fee: 100.00 * 0.95% = 0.95
    // - August total orders fee: 3 * 0.95 = 2.85
    // - September single order fee: 100.00 * 0.95% = 0.95
    // - September total orders fee: 2 * 0.95 = 1.9
    // - Monthly fee charge:
    //   - July (Merchant 'live_on' month): 5.00 - 0.00 = 5.00
    //   - August: 5.00 - 2.85 = 2.15
    //   - September: 5.00 - 1.9 = 3.1
    //   - October: 5.00 - 0.00 = 5.00
    //   - November: 5.00 - 0.00 = 5.00
    //   - December: 5.00 - 0.00 = 5.00
    val response =
        """
        {
          "year": 2024,
          "amountDisbursedWithoutFees": "495.25",
          "feesAmount": "4.75",
          "monthlyFeesChargedCount": 6,
          "monthlyFeesChargedAmount": "25.25"
        }
        """.trimIndent()

    mockMvc
        .perform(
            get("/v1/reports/yearly")
                .queryParam("audited", audited)
                .queryParam("year", "2024")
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
