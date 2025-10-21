package org.egualpam.contexts.payment.disbursement.infrastructure

import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementCriteria
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.springframework.dao.EmptyResultDataAccessException
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.ResultSet
import java.sql.Timestamp
import java.util.UUID

class JdbcDisbursementRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : DisbursementRepository {

  override fun find(id: UUID): Disbursement? {
    val query =
        """
        SELECT 
          id,
          merchant_id,
          payment_date,
          merchant_amount,
          commission_fee_amount,
          created_at
        FROM disbursements
        WHERE id = :id
        FOR UPDATE;
        """.trimIndent()

    val queryParams = MapSqlParameterSource("id", id)

    val rowMapper: (ResultSet, Int) -> Disbursement = { rs, _ ->
      val disbursementId = rs.getString("id")
      val merchantId = rs.getString("merchant_id")
      val merchantAmount = rs.getLong("merchant_amount")
      val commissionFeeAmount = rs.getLong("commission_fee_amount")
      Disbursement.load(
          id = UUID.fromString(disbursementId),
          merchantId = UUID.fromString(merchantId),
          paymentDate = rs.getTimestamp("payment_date").toInstant(),
          merchantAmount = merchantAmount.toBigInteger(),
          commissionFeeAmount = commissionFeeAmount.toBigInteger(),
          createdAt = rs.getTimestamp("created_at").toInstant(),
      )
    }

    return try {
      jdbcTemplate.queryForObject(query, queryParams, rowMapper)
    } catch (_: EmptyResultDataAccessException) {
      null
    }
  }

  override fun find(criteria: DisbursementCriteria): List<Disbursement> {
    val year = criteria.year
    val merchantId = criteria.merchantId

    var query =
        """
        SELECT 
          id,
          merchant_id,
          payment_date,
          merchant_amount,
          commission_fee_amount,
          created_at
        FROM disbursements
        """.trimIndent()

    val queryParams = MapSqlParameterSource()

    year?.let {
      query += " WHERE EXTRACT(YEAR FROM payment_date) = :year"
      queryParams.addValue("year", it)
    }

    merchantId?.let {
      val clause =
          if (query.contains("WHERE")) "AND"
          else "WHERE"
      query += " $clause merchant_id = :merchantId"
      queryParams.addValue("merchantId", it)
    }

    val rowMapper: (ResultSet, Int) -> Disbursement = { rs, _ ->
      val disbursementId = rs.getString("id")
      val merchantId = rs.getString("merchant_id")
      val merchantAmount = rs.getLong("merchant_amount")
      val commissionFeeAmount = rs.getLong("commission_fee_amount")
      Disbursement.load(
          id = UUID.fromString(disbursementId),
          merchantId = UUID.fromString(merchantId),
          paymentDate = rs.getTimestamp("payment_date").toInstant(),
          merchantAmount = merchantAmount.toBigInteger(),
          commissionFeeAmount = commissionFeeAmount.toBigInteger(),
          createdAt = rs.getTimestamp("created_at").toInstant(),
      )
    }

    return jdbcTemplate.query(query, queryParams, rowMapper)
  }

  override fun save(disbursement: Disbursement) {
    val sql =
        """
        INSERT INTO disbursements (
          id,
          merchant_id,
          payment_date,
          merchant_amount,
          commission_fee_amount,
          created_at
        )
        VALUES (
          :id, 
          :merchantId, 
          :paymentDate, 
          :merchantAmount, 
          :commissionFeeAmount,
          :createdAt
        ) ON CONFLICT (id) DO UPDATE SET
            merchant_amount = EXCLUDED.merchant_amount,
            commission_fee_amount = EXCLUDED.commission_fee_amount;
        """.trimIndent()

    val params = mapOf<String, Any>(
        "id" to disbursement.id(),
        "merchantId" to disbursement.merchantId(),
        "paymentDate" to Timestamp.from(disbursement.paymentDate()),
        "merchantAmount" to disbursement.merchantAmount(),
        "commissionFeeAmount" to disbursement.commissionFeeAmount(),
        "createdAt" to Timestamp.from(disbursement.createdAt()),
    )

    jdbcTemplate.update(sql, params)
  }
}
