package org.egualpam.contexts.payment.merchant.infrastructure

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchant
import org.egualpam.contexts.payment.shared.configuration.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate

class LoadMerchantSnapshotTestIT : AbstractIntegrationTest() {

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var createMerchant: CreateMerchant

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  @Test
  fun `merchants are loaded from csv snapshot`() {
    val testee = LoadMerchantSnapshot(
        transactionTemplate,
        createMerchant,
    )
    testee.afterPropertiesSet()

    val query = "SELECT COUNT(*) FROM merchant;"
    val count = jdbcTemplate.queryForObject(
        query,
        MapSqlParameterSource(),
        Int::class.java,
    )

    assertThat(count).isEqualTo(50)
  }
}
