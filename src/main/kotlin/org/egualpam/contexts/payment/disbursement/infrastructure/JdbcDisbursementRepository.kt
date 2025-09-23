package org.egualpam.contexts.payment.disbursement.infrastructure

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.Timestamp
import java.util.UUID

class JdbcDisbursementRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : DisbursementRepository {

  // TODO: Check if this is needed, or could be replace by an exists check
  override fun find(id: UUID): Disbursement? {
    val query =
        """
        SELECT id, merchant_id, payment_date, created_at
        FROM disbursements
        WHERE id = :id
        """.trimIndent()

    val rowMapper = RowMapper { rs, _ ->
      val id = rs.getString("id")
      val merchantId = rs.getString("merchant_id")
      val paymentDate = rs.getTimestamp("payment_date")
      val createdAt = rs.getTimestamp("created_at")
      Disbursement.load(
          id = UUID.fromString(id),
          merchantId = UUID.fromString(merchantId),
          paymentDate = paymentDate.toInstant(),
          createdAt = createdAt.toInstant(),
      )
    }

    return try {
      jdbcTemplate.queryForObject(
          query,
          MapSqlParameterSource("id", id),
          rowMapper,
      )
    } catch (_: Exception) {
      null
    }
  }

  override fun save(disbursement: Disbursement) {
    val sql =
        """
        INSERT INTO disbursements (id, merchant_id, payment_date, created_at)
        VALUES (:id, :merchantId, :paymentDate, :createdAt)
        """.trimIndent()

    val params = mapOf<String, Any>(
        "id" to disbursement.id(),
        "merchantId" to disbursement.merchantId(),
        "paymentDate" to Timestamp.from(disbursement.paymentDate()),
        "createdAt" to Timestamp.from(disbursement.createdAt()),
    )

    jdbcTemplate.update(sql, params)
  }
}
