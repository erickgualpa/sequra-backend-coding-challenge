package org.egualpam.contexts.payment.shared.infrastructure.helper

import org.egualpam.contexts.payment.refund.domain.usecases.CreateRefund
import org.egualpam.contexts.payment.refund.domain.usecases.CreateRefundCommand
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@TestComponent
class RefundTestRepository {

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  @Autowired
  private lateinit var createRefund: CreateRefund

  fun createRefund(id: UUID, orderId: String, amount: String, createdAt: String) {
    transactionTemplate.execute {
      val command = CreateRefundCommand(
          id = id,
          orderId = orderId,
          amount = amount,
          createdAt = createdAt,
      )
      createRefund.execute(command)
    }
  }

  fun find(id: UUID): Map<String, Any>? {
    val query =
        """
        SELECT *
        FROM refunds 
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
