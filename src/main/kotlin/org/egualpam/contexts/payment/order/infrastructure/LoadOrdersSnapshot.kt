package org.egualpam.contexts.payment.order.infrastructure

import com.opencsv.CSVParserBuilder
import com.opencsv.CSVReaderBuilder
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrder
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrderCommand
import org.slf4j.LoggerFactory.getLogger
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.io.InputStreamReader
import java.time.Instant
import java.util.UUID

class LoadOrdersSnapshot(
  private val filename: String,
  private val transactionTemplate: TransactionTemplate,
  private val jdbcTemplate: NamedParameterJdbcTemplate,
  private val createOrder: CreateOrder
) : ApplicationRunner {

  // 2025-09-27 13:35:54

  private val logger = getLogger(this::class.java)
  private val merchantIdsCache = mutableMapOf<String, UUID>()

  override fun run(args: ApplicationArguments?) {
    val start = Instant.now()
    val resource = "snapshots/$filename"

    javaClass.getClassLoader()
        .getResourceAsStream(resource)
        ?.use { inputStream ->
          val csvParser = CSVParserBuilder().withSeparator(';').build()
          val csvReader = CSVReaderBuilder(InputStreamReader(inputStream))
              .withSkipLines(1) // Skip header line
              .withCSVParser(csvParser)
              .build()

          var line = csvReader.readNext()
          while (line != null) {
            val orderId = line[0].trim()
            val merchantReference = line[1].trim()
            val orderAmount = line[2].trim()
            val orderCreatedAt = line[3].trim()

            try {
              createOrder(
                  id = orderId,
                  merchantReference = merchantReference,
                  amount = orderAmount,
                  createdAt = orderCreatedAt,
              )
            } catch (e: Exception) {
              logger.error("Error creating order $orderId", e)
            }

            line = csvReader.readNext()
          }
        }

    val duration = Instant.now().minusMillis(start.toEpochMilli())
    logger.info("Loaded orders snapshot in {} ms", duration.toEpochMilli())
  }

  private fun createOrder(
    id: String,
    merchantReference: String,
    amount: String,
    createdAt: String
  ) {
    transactionTemplate.execute {
      val merchantId = merchantIdsCache.computeIfAbsent(merchantReference) {
        mapMerchantReferenceToId(it)
      }
      val command = CreateOrderCommand(
          id = id,
          merchantId = merchantId,
          amount = amount,
          createdAt = createdAt,
      )
      createOrder.execute(command)
    }
  }

  fun mapMerchantReferenceToId(merchantReference: String): UUID {
    val query =
        """
        SELECT id 
        FROM merchant 
        WHERE reference = :reference
        """.trimIndent()
    return jdbcTemplate.queryForObject(
        query,
        mapOf("reference" to merchantReference),
        UUID::class.java,
    )!!
  }
}
