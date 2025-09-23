package org.egualpam.contexts.payment.shared.infrastructure.helper

import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchant
import org.egualpam.contexts.payment.merchant.domain.usecases.CreateMerchantCommand
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@TestComponent
class MerchantTestRepository {

  @Autowired
  private lateinit var transactionTemplate: TransactionTemplate

  @Autowired
  private lateinit var createMerchant: CreateMerchant

  @Autowired
  private lateinit var jdbcTemplate: NamedParameterJdbcTemplate

  fun createMerchant(
    id: UUID,
    reference: String,
    email: String,
    liveOn: String,
    disbursementFrequency: String,
    minimumMonthlyFee: String
  ) {
    transactionTemplate.executeWithoutResult {
      val command = CreateMerchantCommand(
          id,
          reference,
          email,
          liveOn,
          disbursementFrequency,
          minimumMonthlyFee,
      )
      createMerchant.execute(command)
    }
  }

  fun clear() {
    jdbcTemplate.jdbcTemplate.update("TRUNCATE TABLE merchant CASCADE;")
  }
}
