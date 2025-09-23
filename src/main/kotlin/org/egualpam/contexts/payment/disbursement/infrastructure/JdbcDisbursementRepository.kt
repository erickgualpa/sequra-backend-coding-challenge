package org.egualpam.contexts.payment.disbursement.infrastructure

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.Timestamp
import java.util.UUID

class JdbcDisbursementRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : DisbursementRepository {

  override fun exists(id: UUID): Boolean {
    val query =
        """
        SELECT COUNT(1)
        FROM disbursements
        WHERE id = :id
        """.trimIndent()

    val queryParams = MapSqlParameterSource("id", id)

    return jdbcTemplate.queryForObject(query, queryParams, Int::class.java) == 1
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
