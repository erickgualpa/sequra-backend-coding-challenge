package org.egualpam.contexts.payment.disbursement.infrastructure

import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulkCommand
import org.slf4j.LoggerFactory.getLogger
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.transaction.support.TransactionTemplate
import java.sql.Timestamp
import java.util.UUID

class CalculateDisbursementsInBulkTask(
  private val transactionTemplate: TransactionTemplate,
  private val jdbcTemplate: NamedParameterJdbcTemplate,
  private val calculateDisbursementsInBulk: CalculateDisbursementsInBulk
) {

  private val logger = getLogger(this::class.java)

  @Scheduled(fixedDelayString = "\${tasks.calculate-disbursements-in-bulk.fixed-delay}")
  fun run() {
    val query =
        """
        SELECT 
          o.id as order_id,
          o.created_at as order_created_at,
          m.id as merchant_id,
          m.live_on as merchant_live_on,
          m.disbursement_frequency as merchant_disbursement_frequency
        FROM orders o
        INNER JOIN merchant m ON m.id = o.merchant_id
        WHERE o.disbursement_id IS NULL
        ORDER BY m.id, o.created_at ASC
        LIMIT 1000;
        """.trimIndent()

    transactionTemplate.executeWithoutResult {
      val rowsByMerchantId =
          jdbcTemplate.queryForList(query, MapSqlParameterSource())
              .groupBy { row -> row["merchant_id"] as UUID }

      rowsByMerchantId.forEach { (merchantId, rows) ->
        val firstRow = rows.first()
        val merchantLiveOn = firstRow["merchant_live_on"] as Timestamp
        val merchantDisbursementFrequency = firstRow["merchant_disbursement_frequency"] as String

        val orders = rows.map { row ->
          val orderId = row["order_id"] as String
          val orderCreatedAt = row["order_created_at"] as Timestamp
          CalculateDisbursementsInBulkCommand.Order(
              id = orderId,
              createdAt = orderCreatedAt.toInstant(),
          )
        }

        val command = CalculateDisbursementsInBulkCommand(
            merchantId = merchantId,
            merchantLiveOn = merchantLiveOn.toInstant(),
            merchantDisbursementFrequency = merchantDisbursementFrequency,
            orders = orders.toSet(),
        )
        calculateDisbursementsInBulk.execute(command)

        logger.info("Disbursements calculated for merchant $merchantId")
      }
    }
  }
}
