package org.egualpam.contexts.payment.refund.infrastructure

import org.egualpam.contexts.payment.refund.domain.Refund
import org.egualpam.contexts.payment.refund.domain.RefundCriteria
import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.Timestamp
import java.util.UUID

class JdbcRefundRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : RefundRepository {

  override fun find(criteria: RefundCriteria): List<Refund> {
    val ids = criteria.ids

    val query =
        """
        select 
          id, 
          order_id, 
          disbursement_id, 
          amount_in_cents,
          merchant_amount_diff_in_cents,
          commission_fee_amount_diff_in_cents,
          created_at
        from refunds
        where id in (:ids)
        """.trimIndent()

    val params = MapSqlParameterSource("ids", ids)

    val rowMapper = RowMapper { rs, _ ->
      val refundId = rs.getString("id")
      val orderId = rs.getString("order_id")
      val disbursementId = rs.getString("disbursement_id")?.let { UUID.fromString(it) }
      val amountInCents = rs.getLong("amount_in_cents")
      val merchantAmountDiffInCents = rs.getLong("merchant_amount_diff_in_cents")
      val commissionFeeAmountDiffInCents = rs.getLong("commission_fee_amount_diff_in_cents")
      val createdAt = rs.getTimestamp("created_at")

      Refund.load(
          id = UUID.fromString(refundId),
          orderId = orderId,
          disbursementId = disbursementId,
          amountInCents = amountInCents.toBigInteger(),
          merchantAmountDiffInCents = merchantAmountDiffInCents.toBigInteger(),
          commissionFeeAmountDiffInCents = commissionFeeAmountDiffInCents.toBigInteger(),
          createdAt = createdAt.toInstant(),
      )
    }

    return jdbcTemplate.query(query, params, rowMapper)
  }

  override fun save(refund: Refund) {
    val sql =
        """
        INSERT INTO refunds (
          id, 
          order_id, 
          disbursement_id, 
          amount_in_cents, 
          merchant_amount_diff_in_cents,
          commission_fee_amount_diff_in_cents,
          created_at
        )
        VALUES (
          :id, 
          :orderId, 
          :disbursementId, 
          :amountInCents, 
          :merchantAmountDiffInCents,
          :commissionFeeAmountDiffInCents,
          :createdAt
        )
        ON CONFLICT (id) DO NOTHING;
        """.trimIndent()

    val sqlParams = MapSqlParameterSource()
        .addValue("id", refund.id())
        .addValue("orderId", refund.orderId())
        .addValue("amountInCents", refund.amountInCents())
        .addValue("merchantAmountDiffInCents", refund.merchantAmountDiffInCents())
        .addValue("commissionFeeAmountDiffInCents", refund.commissionFeeAmountDiffInCents())
        .addValue("disbursementId", refund.disbursementId())
        .addValue("createdAt", Timestamp.from(refund.createdAt()))

    jdbcTemplate.update(sql, sqlParams)
  }

  override fun save(refunds: List<Refund>) {
    if (refunds.isEmpty()) return

    val sql =
        """
        INSERT INTO refunds (
          id, 
          order_id, 
          disbursement_id, 
          amount_in_cents, 
          merchant_amount_diff_in_cents,
          commission_fee_amount_diff_in_cents,
          created_at
        )
        VALUES (
          :id, 
          :orderId, 
          :disbursementId, 
          :amountInCents, 
          :merchantAmountDiffInCents,
          :commissionFeeAmountDiffInCents,
          :createdAt
        )
        ON CONFLICT (id) DO UPDATE SET
          disbursement_id = EXCLUDED.disbursement_id
        """.trimIndent()

    val params = refunds.map { refund ->
      mapOf<String, Any?>(
          "id" to refund.id(),
          "orderId" to refund.orderId(),
          "amountInCents" to refund.amountInCents(),
          "merchantAmountDiffInCents" to refund.merchantAmountDiffInCents(),
          "commissionFeeAmountDiffInCents" to refund.commissionFeeAmountDiffInCents(),
          "disbursementId" to refund.disbursementId(),
          "createdAt" to Timestamp.from(refund.createdAt()),
      )
    }.toTypedArray()

    jdbcTemplate.batchUpdate(sql, params)
  }
}
