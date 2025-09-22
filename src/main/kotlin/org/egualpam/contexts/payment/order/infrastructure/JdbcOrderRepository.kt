package org.egualpam.contexts.payment.order.infrastructure

import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.sql.Timestamp

class JdbcOrderRepository(
  private val jdbcTemplate: NamedParameterJdbcTemplate
) : OrderRepository {

  override fun find(id: String): Order {
    TODO("Not yet implemented")
  }

  override fun save(order: Order) {
    val sql =
        """
        INSERT INTO orders (id, merchant_id, amount_in_cents, commission_fee, created_at)
        VALUES (
            :id, 
            :merchantId, 
            :amountInCents, 
            :commissionFee,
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
            .addValue("createdAt", Timestamp.from(order.createdAt()))

    jdbcTemplate.update(sql, sqlParams)
  }

  override fun save(orders: List<Order>) {
    TODO("Not yet implemented")
  }
}
