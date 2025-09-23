package org.egualpam.contexts.payment.shared.infrastructure.helper

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import java.util.UUID

@TestComponent
class DisbursementTestRepository {

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  fun find(id: UUID): Map<String, Any>? {
    val query =
        """
        SELECT *
        FROM disbursements 
        WHERE id = :id
        """.trimIndent()

    val queryParams = mapOf("id" to id)

    return jdbcTemplate.queryForMap(query, queryParams)
  }
}
