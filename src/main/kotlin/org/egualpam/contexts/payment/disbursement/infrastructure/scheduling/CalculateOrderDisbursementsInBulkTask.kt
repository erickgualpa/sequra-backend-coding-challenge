package org.egualpam.contexts.payment.disbursement.infrastructure.scheduling

import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulkCommand
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateDisbursementsInBulkCommand.Order
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateOrderDisbursementsInBulk
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.transaction.support.TransactionTemplate
import java.sql.Timestamp
import java.util.UUID

class CalculateOrderDisbursementsInBulkTask(
  private val batchSize: Int,
  private val transactionTemplate: TransactionTemplate,
  private val jdbcTemplate: NamedParameterJdbcTemplate,
  private val calculateOrderDisbursementsInBulk: CalculateOrderDisbursementsInBulk
) {

  private val logger = LoggerFactory.getLogger(this::class.java)

  @Scheduled(fixedRateString = "\${tasks.calculate-disbursements-in-bulk.fixed-rate}")
  fun run() {
    try {
      calculateDisbursementsInBulk()
    } catch (cause: Exception) {
      logger.error("Error calculating disbursements in bulk", cause)
    }
  }

  private fun calculateDisbursementsInBulk() {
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
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED;
        """.trimIndent()

    transactionTemplate.executeWithoutResult {
      val queryParams = MapSqlParameterSource("batchSize", batchSize)
      val rowsByMerchantId =
          jdbcTemplate.queryForList(query, queryParams)
              .groupBy { row -> row["merchant_id"] as UUID }

      rowsByMerchantId.forEach { (merchantId, rows) ->
        val firstRow = rows.first()
        val merchantLiveOn = firstRow["merchant_live_on"] as Timestamp
        val merchantDisbursementFrequency = firstRow["merchant_disbursement_frequency"] as String

        val orders = rows.map { row ->
          val orderId = row["order_id"] as String
          val orderCreatedAt = row["order_created_at"] as Timestamp
          Order(
              id = orderId,
              createdAt = orderCreatedAt.toInstant(),
          )
        }

        try {
          val command = CalculateDisbursementsInBulkCommand(
              merchantId = merchantId,
              merchantLiveOn = merchantLiveOn.toInstant(),
              merchantDisbursementFrequency = merchantDisbursementFrequency,
              orders = orders.toSet(),
          )
          calculateOrderDisbursementsInBulk.execute(command)
        } catch (cause: Exception) {
          logger.error("Error calculating disbursements for merchant $merchantId", cause)
          throw cause
        }

        logger.info("Disbursements calculated for ${orders.size} orders from merchant $merchantId")
      }
    }
  }
}
