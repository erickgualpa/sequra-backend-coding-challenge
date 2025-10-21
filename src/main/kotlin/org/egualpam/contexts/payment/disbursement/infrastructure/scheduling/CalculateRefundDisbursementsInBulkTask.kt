package org.egualpam.contexts.payment.disbursement.infrastructure.scheduling

import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateRefundDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateRefundDisbursementsInBulkCommand
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.transaction.support.TransactionTemplate
import java.sql.Timestamp
import java.util.UUID

class CalculateRefundDisbursementsInBulkTask(
  private val batchSize: Int,
  private val transactionTemplate: TransactionTemplate,
  private val jdbcTemplate: NamedParameterJdbcTemplate,
  private val calculateRefundDisbursementsInBulk: CalculateRefundDisbursementsInBulk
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
          r.id as refund_id,
          r.created_at as refund_created_at,
          m.id as merchant_id,
          m.live_on as merchant_live_on,
          m.disbursement_frequency as merchant_disbursement_frequency
        FROM refunds r
        INNER JOIN orders o ON o.id = r.order_id
        INNER JOIN merchant m ON m.id = o.merchant_id
        WHERE r.disbursement_id IS NULL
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

        val refunds = rows.map { row ->
          val refundId = row["refund_id"] as UUID
          val refundCreatedAt = row["refund_created_at"] as Timestamp

          CalculateRefundDisbursementsInBulkCommand.Refund(
              id = refundId,
              createdAt = refundCreatedAt.toInstant(),
          )
        }

        val command = CalculateRefundDisbursementsInBulkCommand(
            merchantId = merchantId,
            merchantLiveOn = merchantLiveOn.toInstant(),
            merchantDisbursementFrequency = merchantDisbursementFrequency,
            refunds = refunds.toSet(),
        )

        try {
          calculateRefundDisbursementsInBulk.execute(command)
        } catch (cause: Exception) {
          logger.error("Error calculating disbursements for merchant $merchantId", cause)
          throw cause
        }

        logger.info("Disbursements calculated for ${refunds.size} refunds from merchant $merchantId")
      }
    }
  }
}
