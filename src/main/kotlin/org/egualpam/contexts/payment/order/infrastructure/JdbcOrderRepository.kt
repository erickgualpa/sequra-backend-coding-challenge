package org.egualpam.contexts.payment.order.infrastructure

import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.springframework.dao.EmptyResultDataAccessException
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.math.BigInteger
import java.sql.Timestamp
import java.util.UUID

class JdbcOrderRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : OrderRepository {
  override fun exists(id: String): Boolean {
    val query =
        """
        SELECT COUNT(1)
        FROM orders
        WHERE id = :id
        """.trimIndent()

    val queryParams = MapSqlParameterSource("id", id)

    return jdbcTemplate.queryForObject(query, queryParams, Int::class.java) == 1
  }

  override fun find(id: String): Order? {
    val query =
        """
        SELECT 
          id,
          merchant_id,
          amount_in_cents,
          commission_fee,
          commission_fee_amount_in_cents,
          disbursement_id,
          created_at
        FROM orders
        WHERE id = :id
        """.trimIndent()

    val rowMapper = RowMapper { rs, _ ->
      val id = rs.getString("id")
      val merchantId = rs.getString("merchant_id")
      val amountInCents = rs.getLong("amount_in_cents")
      val commissionFee = rs.getBigDecimal("commission_fee")
      val commissionFeeAmountInCents = rs.getLong("commission_fee_amount_in_cents")
      val disbursementId: String? = rs.getString("disbursement_id")
      val createdAt = rs.getTimestamp("created_at")
      Order.load(
          id = id,
          merchantId = UUID.fromString(merchantId),
          amountInCents = BigInteger.valueOf(amountInCents),
          commissionFee = commissionFee,
          commissionFeeAmountInCents = commissionFeeAmountInCents.toBigInteger(),
          createdAt = createdAt.toInstant(),
          disbursementId = disbursementId?.let { UUID.fromString(it) },
      )
    }

    return try {
      jdbcTemplate.queryForObject(query, MapSqlParameterSource("id", id), rowMapper)
    } catch (_: EmptyResultDataAccessException) {
      null
    }
  }

  override fun find(criteria: OrderCriteria): List<Order> {
    val ids = criteria.ids
    val disbursementId = criteria.disbursementId

    var query =
        """
         SELECT 
          id,
          merchant_id,
          amount_in_cents,
          commission_fee,
          commission_fee_amount_in_cents,
          disbursement_id,
          created_at
        FROM orders
        """.trimIndent()

    val params = MapSqlParameterSource()

    ids?.let {
      query += " WHERE id IN (:ids)"
      params.addValue("ids", it)
    }

    disbursementId?.let {
      val clause =
          if (query.contains("WHERE")) "AND"
          else "WHERE"
      query += " $clause disbursement_id = :disbursementId"
      params.addValue("disbursementId", it)
    }

    val rowMapper = RowMapper { rs, _ ->
      val id = rs.getString("id")
      val merchantId = rs.getString("merchant_id")
      val amountInCents = rs.getLong("amount_in_cents")
      val commissionFee = rs.getBigDecimal("commission_fee")
      val commissionFeeAmountInCents = rs.getLong("commission_fee_amount_in_cents")
      val createdAt = rs.getTimestamp("created_at")
      Order.load(
          id = id,
          merchantId = UUID.fromString(merchantId),
          amountInCents = BigInteger.valueOf(amountInCents),
          commissionFee = commissionFee,
          commissionFeeAmountInCents = commissionFeeAmountInCents.toBigInteger(),
          createdAt = createdAt.toInstant(),
          disbursementId = disbursementId,
      )
    }

    return jdbcTemplate.query(query, params, rowMapper)
  }

  override fun save(order: Order) {
    val sql =
        """
        INSERT INTO orders (
          id,
          merchant_id,
          amount_in_cents,
          commission_fee,
          commission_fee_amount_in_cents,
          created_at
        )
        VALUES (
            :id, 
            :merchantId, 
            :amountInCents, 
            :commissionFee,
            :commissionFeeAmountInCents,
            :createdAt
        )
        ON CONFLICT (id) DO NOTHING;
        """.trimIndent()

    val sqlParams =
        MapSqlParameterSource()
            .addValue("id", order.id())
            .addValue("merchantId", order.merchantId())
            .addValue("amountInCents", order.amountInCents())
            .addValue("commissionFee", order.commissionFee())
            .addValue("commissionFeeAmountInCents", order.commissionFeeAmountInCents())
            .addValue("createdAt", Timestamp.from(order.createdAt()))

    jdbcTemplate.update(sql, sqlParams)
  }

  override fun save(orders: List<Order>) {
    if (orders.isEmpty()) return

    val sql =
        """
        INSERT INTO orders (
          id,
          merchant_id,
          amount_in_cents,
          commission_fee,
          commission_fee_amount_in_cents,
          created_at,
          disbursement_id
        )
        VALUES (
          :id, 
          :merchantId, 
          :amountInCents, 
          :commissionFee,
          :commissionFeeAmountInCents,
          :createdAt,
          :disbursementId
        )
        ON CONFLICT (id) DO UPDATE SET
          disbursement_id = EXCLUDED.disbursement_id
        """.trimIndent()

    val params = orders.map { order ->
      mapOf<String, Any?>(
          "id" to order.id(),
          "merchantId" to order.merchantId(),
          "amountInCents" to order.amountInCents(),
          "commissionFee" to order.commissionFee(),
          "commissionFeeAmountInCents" to order.commissionFeeAmountInCents(),
          "disbursementId" to order.disbursementId(),
          "createdAt" to Timestamp.from(order.createdAt()),
      )
    }.toTypedArray()

    jdbcTemplate.batchUpdate(sql, params)
  }
}
