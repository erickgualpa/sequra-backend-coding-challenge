package org.egualpam.contexts.payment.shared.infrastructure.helper

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate

@TestComponent
class OrderTestRepository {

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  fun find(id: String): Map<String, Any>? {
    val query =
        """
        SELECT *
        FROM orders 
        WHERE id = :id
        """.trimIndent()

    val queryParams = mapOf("id" to id)

    return jdbcTemplate.queryForMap(query, queryParams)
  }
}
