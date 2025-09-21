package org.egualpam.contexts.payment.merchant.infrastructure

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchant
import org.egualpam.contexts.payment.shared.infrastructure.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

class LoadMerchantSnapshotTestIT : AbstractIntegrationTest() {

  @Value("\${snapshots.merchants}")
  private lateinit var filename: String

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var createMerchant: CreateMerchant

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  @Test
  fun `merchants are loaded from csv snapshot`() {
    // STEP 1 -> Trigger snapshot loading
    val testee = LoadMerchantSnapshot(
        filename,
        transactionTemplate,
        createMerchant,
    )
    testee.afterPropertiesSet()

    // STEP 2 -> Check the number of orders loaded
    val countQuery = "SELECT COUNT(*) FROM merchant;"
    val count = jdbcTemplate.queryForObject(
        countQuery,
        MapSqlParameterSource(),
        Int::class.java,
    )

    assertThat(count).isEqualTo(50)

    // STEP 3 -> Check details from a single order
    val singleMerchantQuery =
        """
        SELECT *
        FROM merchant
        WHERE id = :id
        """.trimIndent()

    val params =
        MapSqlParameterSource("id", UUID.fromString("bc158d8f-ab1d-43d2-970b-f13e7abb31af"))

    val singleMerchant = jdbcTemplate.queryForMap(singleMerchantQuery, params)

    val expectedLiveOn = Timestamp.from(Instant.parse("2023-01-14T00:00:00Z"))
    assertThat(singleMerchant).satisfies(
        {
          assertThat(it["reference"]).isEqualTo("witting_llc")
          assertThat(it["email"]).isEqualTo("info@witting-llc.com")
          assertThat(it["live_on"]).isEqualTo(expectedLiveOn)
          assertThat(it["disbursement_frequency"]).isEqualTo("DAILY")
          assertThat(it["minimum_monthly_fee"]).isEqualTo(BigDecimal("15.00"))
        },
    )
  }
}
