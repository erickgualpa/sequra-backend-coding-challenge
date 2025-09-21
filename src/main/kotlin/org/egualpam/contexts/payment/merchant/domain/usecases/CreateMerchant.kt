package org.egualpam.contexts.payment.merchant.domain.usecases

import org.egualpam.contexts.payment.merchant.domain.Merchant
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.shared.domain.isoLocalDateToUTC
import java.time.Clock
import java.util.UUID

class CreateMerchant(
  private val repository: MerchantRepository,
  private val clock: Clock
) {
  fun execute(command: CreateMerchantCommand) {
    val liveOn = isoLocalDateToUTC(command.liveOn)
    val merchant = Merchant.create(
        id = command.id,
        reference = command.reference,
        email = command.email,
        liveOn = liveOn,
        disbursementFrequency = command.disbursementFrequency,
        minimumMonthlyFee = command.minimumMonthlyFee,
        createdAt = clock.instant(),
    )
    repository.save(merchant)
  }
}

data class CreateMerchantCommand(
  val id: UUID,
  val reference: String,
  val email: String,
  val liveOn: String,
  val disbursementFrequency: String,
  val minimumMonthlyFee: String
)
