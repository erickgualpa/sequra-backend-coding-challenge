package org.egualpam.contexts.payment.merchant.infrastructure

import com.opencsv.CSVParserBuilder
import com.opencsv.CSVReaderBuilder
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchant
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchantCommand
import org.slf4j.LoggerFactory.getLogger
import org.springframework.beans.factory.InitializingBean
import org.springframework.transaction.support.TransactionTemplate
import java.io.InputStreamReader
import java.time.Instant
import java.util.UUID

class LoadMerchantSnapshot(
  private val filename: String,
  private val transactionTemplate: TransactionTemplate,
  private val createMerchant: CreateMerchant
) : InitializingBean {

  private val logger = getLogger(this::class.java)

  override fun afterPropertiesSet() {
    val start = Instant.now().toEpochMilli()

    val resource = "snapshots/$filename"

    javaClass.getClassLoader()
        .getResourceAsStream(resource)
        ?.use { inputStream ->
          val csvParser = CSVParserBuilder().withSeparator(';').build()
          val csvReader = CSVReaderBuilder(InputStreamReader(inputStream))
              .withSkipLines(1) // Skip header line
              .withCSVParser(csvParser)
              .build()

          csvReader.readAll().forEach { line ->
            val merchantId = line[0].trim()
            val merchantReference = line[1].trim()
            val merchantEmail = line[2].trim()
            val merchantLiveOn = line[3].trim()
            val merchantDisbursementFrequency = line[4].trim()
            val merchantMinimumMonthlyFee = line[5].trim()

            try {
              createMerchant(
                  id = merchantId,
                  reference = merchantReference,
                  email = merchantEmail,
                  liveOn = merchantLiveOn,
                  disbursementFrequency = merchantDisbursementFrequency,
                  minimumMonthlyFee = merchantMinimumMonthlyFee,
              )
            } catch (e: Exception) {
              logger.error("Error creating merchant $merchantId", e)
            }
          }
        }

    val duration = Instant.now().minusMillis(start).toEpochMilli()
    logger.info("Loaded merchants snapshot in {} ms", duration)
  }

  private fun createMerchant(
    id: String,
    reference: String,
    email: String,
    liveOn: String,
    disbursementFrequency: String,
    minimumMonthlyFee: String
  ) {
    transactionTemplate.execute {
      val command = CreateMerchantCommand(
          id = UUID.fromString(id),
          reference = reference,
          email = email,
          liveOn = liveOn,
          disbursementFrequency = disbursementFrequency,
          minimumMonthlyFee = minimumMonthlyFee,
      )
      createMerchant.execute(command)
    }
  }
}
