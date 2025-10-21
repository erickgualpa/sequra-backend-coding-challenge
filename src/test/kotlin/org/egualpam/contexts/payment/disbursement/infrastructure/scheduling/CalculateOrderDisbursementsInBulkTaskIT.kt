package org.egualpam.contexts.payment.disbursement.infrastructure.scheduling

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateOrderDisbursementsInBulk
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.shaded.org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric
import java.util.UUID
import java.util.UUID.randomUUID

class CalculateOrderDisbursementsInBulkTaskIT(
  @param:Value("\${tasks.calculate-disbursements-in-bulk.batch-size}") private val batchSize: Int
) : AbstractIntegrationTest() {

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  @Autowired
  private lateinit var calculateOrderDisbursementsInBulk: CalculateOrderDisbursementsInBulk

  @Test
  fun `disbursement is updated when a new related order is created`() {
    // STEP 1 -> Create merchant
    val merchantId = randomUUID()
    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = randomAlphanumeric(10),
        email = "merchant@email.com",
        liveOn = "2022-11-25",
        disbursementFrequency = "DAILY",
        minimumMonthlyFee = "0.0",
    )
    // STEP 2 -> Create order
    val orderId = randomUUID().toString()
    val orderAmount = "125.55"
    val orderCreatedAt = "2025-01-01"
    orderTestRepository.createOrder(
        id = orderId,
        merchantId = merchantId,
        amount = orderAmount,
        createdAt = orderCreatedAt,
    )

    // STEP 3 -> Calculate disbursements
    val testee = CalculateOrderDisbursementsInBulkTask(
        batchSize,
        transactionTemplate,
        jdbcTemplate,
        calculateOrderDisbursementsInBulk,
    )
    testee.run()

    // STEP 4 -> Check disbursement
    val disbursementId = orderTestRepository.find(orderId)?.get("disbursement_id")
    assertNotNull(disbursementId)
    val disbursement = disbursementTestRepository.find(disbursementId as UUID)
    assertThat(disbursement).satisfies(
        {
          assertThat(it["merchant_amount"]).isEqualTo(12436L)
          assertThat(it["commission_fee_amount"]).isEqualTo(119L)
        },
    )

    // STEP 5 -> Create new order with same details
    val newOrderId = randomUUID().toString()
    orderTestRepository.createOrder(
        id = newOrderId,
        merchantId = merchantId,
        amount = orderAmount,
        createdAt = orderCreatedAt,
    )

    // STEP 6 -> Run the task again
    testee.run()

    // STEP 7 -> Validate disbursement has been updated
    val updatedDisbursement = disbursementTestRepository.find(disbursementId)
    assertThat(updatedDisbursement).satisfies(
        {
          assertThat(it["merchant_amount"]).isEqualTo(24872L)
          assertThat(it["commission_fee_amount"]).isEqualTo(238L)
        },
    )
  }
}
