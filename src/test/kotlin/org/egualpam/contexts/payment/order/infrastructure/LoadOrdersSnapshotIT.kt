package org.egualpam.contexts.payment.order.infrastructure

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrder
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.util.UUID.randomUUID

class LoadOrdersSnapshotIT : AbstractIntegrationTest() {

  @Value("\${snapshots.orders}")
  private lateinit var filename: String

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  @Autowired
  private lateinit var createOrder: CreateOrder

  @Test
  fun `orders are loaded`() {
    // STEP 1 -> Create merchant matching all test orders
    val merchantId = randomUUID()
    merchantTestRepository.createMerchant(
        id = merchantId,
        reference = "padberg_group",
        email = "info@cartwright-and-sons.com",
        liveOn = "2022-10-13",
        disbursementFrequency = "DAILY",
        minimumMonthlyFee = "0.0",
    )

    // STEP 2 -> Trigger snapshot loading
    val testee = LoadOrdersSnapshot(
        filename,
        transactionTemplate,
        jdbcTemplate,
        createOrder,
    )
    testee.afterPropertiesSet()

    // STEP 3 -> Check the number of orders loaded
    val countQuery = "SELECT COUNT(*) FROM orders;"
    val count = jdbcTemplate.queryForObject(
        countQuery,
        MapSqlParameterSource(),
        Int::class.java,
    )

    assertThat(count).isEqualTo(50)

    // STEP 4 -> Check details from a single order
    val singleOrderQuery =
        """
        SELECT *
        FROM orders
        WHERE id = :id
        """.trimIndent()

    val params =
        MapSqlParameterSource("id", "e653f3e14bc4")

    val singleOrder = jdbcTemplate.queryForMap(singleOrderQuery, params)

    assertThat(singleOrder).satisfies(
        {
          assertThat(it["merchant_id"]).isEqualTo(merchantId)
          assertThat(it["amount_in_cents"]).isEqualTo(10229L)
          assertThat(it["commission_fee"]).isEqualTo(BigDecimal("0.95"))
        },
    )
  }
}
