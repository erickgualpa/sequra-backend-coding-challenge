package org.egualpam.contexts.payment.disbursement.domain.usecases

import java.time.Instant
import java.util.UUID

class CalculateDisbursementsInBulk {
  fun execute(command: CalculateDisbursementsInBulkCommand) {}
}

data class CalculateDisbursementsInBulkCommand(
  val merchantId: UUID,
  val merchantLiveOn: Instant,
  val merchantDisbursementFrequency: String,
  val orders: Set<Order>,
) {
  data class Order(val id: String, val createdAt: Instant)
}
