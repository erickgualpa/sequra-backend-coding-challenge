package org.egualpam.contexts.payment.merchant.infrastructure

import org.egualpam.contexts.payment.merchant.domain.Merchant
import org.egualpam.contexts.payment.merchant.domain.MerchantCriteria
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.springframework.dao.EmptyResultDataAccessException
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.Timestamp
import java.util.UUID

class JdbcMerchantRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : MerchantRepository {

  override fun find(id: UUID): Merchant? {
    val query =
        """
        SELECT id, reference, email, live_on, disbursement_frequency, minimum_monthly_fee_in_cents, created_at
        FROM merchant
        WHERE id = :id
        """.trimIndent()

    val params = MapSqlParameterSource("id", id)

    val rowMapper = RowMapper { rs, _ ->
      val id = rs.getString("id")
      val liveOn = rs.getTimestamp("live_on")
      val disbursementFrequency = rs.getString("disbursement_frequency")
      val minimumMonthlyFeeInCents = rs.getLong("minimum_monthly_fee_in_cents")
      val createdAt = rs.getTimestamp("created_at")
      Merchant.load(
          id = UUID.fromString(id),
          reference = rs.getString("reference"),
          email = rs.getString("email"),
          liveOn = liveOn.toInstant(),
          disbursementFrequency = MerchantDisbursementFrequency.from(disbursementFrequency),
          minimumMonthlyFeeInCents = minimumMonthlyFeeInCents.toBigInteger(),
          createdAt = createdAt.toInstant(),
      )
    }

    return try {
      jdbcTemplate.queryForObject(query, params, rowMapper)
    } catch (_: EmptyResultDataAccessException) {
      null
    }
  }

  override fun find(criteria: MerchantCriteria): List<Merchant> {
    val query =
        """
        SELECT 
          id,
          reference,
          email,
          live_on,
          disbursement_frequency,
          minimum_monthly_fee_in_cents,
          created_at
        FROM merchant
        WHERE live_on < :liveOnTo
        """.trimIndent()

    val params = MapSqlParameterSource()
    // TODO: Allow filtering by both limits
    params.addValue("liveOnTo", Timestamp.from(criteria.liveOn.to))

    val rowMapper = RowMapper { rs, _ ->
      val id = rs.getString("id")
      val liveOn = rs.getTimestamp("live_on")
      val disbursementFrequency = rs.getString("disbursement_frequency")
      val minimumMonthlyFeeInCents = rs.getLong("minimum_monthly_fee_in_cents")
      val createdAt = rs.getTimestamp("created_at")
      Merchant.load(
          id = UUID.fromString(id),
          reference = rs.getString("reference"),
          email = rs.getString("email"),
          liveOn = liveOn.toInstant(),
          disbursementFrequency = MerchantDisbursementFrequency.from(disbursementFrequency),
          minimumMonthlyFeeInCents = minimumMonthlyFeeInCents.toBigInteger(),
          createdAt = createdAt.toInstant(),
      )
    }

    return jdbcTemplate.query(query, params, rowMapper)
  }

  override fun save(merchant: Merchant) {
    val sql =
        """
        INSERT INTO merchant (id, reference, email, live_on, disbursement_frequency, minimum_monthly_fee_in_cents, created_at)
        VALUES (:id, :reference, :email, :liveOn, :disbursementFrequency, :minimumMonthlyFeeInCents, :createdAt)
        ON CONFLICT (id) DO NOTHING;
        """.trimIndent()

    val sqlParameterSource =
        MapSqlParameterSource()
            .addValue("id", merchant.id())
            .addValue("reference", merchant.reference())
            .addValue("email", merchant.email())
            .addValue("liveOn", Timestamp.from(merchant.liveOn()))
            .addValue("disbursementFrequency", merchant.disbursementFrequency().name)
            .addValue("minimumMonthlyFeeInCents", merchant.minimumMonthlyFeeInCents())
            .addValue("createdAt", Timestamp.from(merchant.createdAt()))

    jdbcTemplate.update(sql, sqlParameterSource)
  }
}
