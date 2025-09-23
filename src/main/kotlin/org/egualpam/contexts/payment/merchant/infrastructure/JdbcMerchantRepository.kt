package org.egualpam.contexts.payment.merchant.infrastructure

import org.egualpam.contexts.payment.merchant.domain.Merchant
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.Timestamp

class JdbcMerchantRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : MerchantRepository {
  override fun save(merchant: Merchant) {
    val sql =
        """
        INSERT INTO merchant (id, reference, email, live_on, disbursement_frequency, minimum_monthly_fee, created_at)
        VALUES (:id, :reference, :email, :liveOn, :disbursementFrequency, :minimumMonthlyFee, :createdAt)
        ON CONFLICT (id) DO NOTHING;
        """.trimIndent()

    val sqlParameterSource =
        MapSqlParameterSource()
            .addValue("id", merchant.id())
            .addValue("reference", merchant.reference())
            .addValue("email", merchant.email())
            .addValue("liveOn", Timestamp.from(merchant.liveOn()))
            .addValue("disbursementFrequency", merchant.disbursementFrequency().name)
            .addValue("minimumMonthlyFee", merchant.minimumMonthlyFee())
            .addValue("createdAt", Timestamp.from(merchant.createdAt()))

    jdbcTemplate.update(sql, sqlParameterSource)
  }
}
