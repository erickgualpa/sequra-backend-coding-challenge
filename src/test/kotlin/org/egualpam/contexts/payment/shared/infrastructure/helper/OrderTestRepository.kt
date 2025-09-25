package org.egualpam.contexts.payment.shared.infrastructure.helper

import org.egualpam.contexts.payment.order.domain.usecases.CreateOrder
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrderCommand
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@TestComponent
class OrderTestRepository {

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var createOrder: CreateOrder

  fun createOrder(id: String, merchantId: UUID, amount: String, createdAt: String) {
    transactionTemplate.executeWithoutResult {
      val command = CreateOrderCommand(
          id = id,
          merchantId = merchantId,
          amount = amount,
          createdAt = createdAt,
      )
      createOrder.execute(command)
    }
  }

  fun find(id: String): Map<String, Any>? {
    val query =
        """
        SELECT *
        FROM orders 
        WHERE id = :id
        """.trimIndent()

    val queryParams = mapOf("id" to id)

    return try {
      jdbcTemplate.queryForMap(query, queryParams)
    } catch (_: Exception) {
      null
    }
  }
}
