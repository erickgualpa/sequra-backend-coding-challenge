package org.egualpam.contexts.payment.disbursement.domain

import java.time.Instant
import java.util.UUID

class Disbursement private constructor(
  private val id: UUID,
  private val merchantId: UUID,
  private val paymentDate: Instant,
  private val createdAt: Instant
) {

  companion object {
    fun generateId(merchantId: UUID, paymentDate: Instant): UUID =
        UUID.nameUUIDFromBytes(
            "${merchantId}__${paymentDate}".toByteArray(),
        )

    fun load(
      id: UUID,
      merchantId: UUID,
      paymentDate: Instant,
      createdAt: Instant
    ) = Disbursement(id, merchantId, paymentDate, createdAt)

    fun create(
      id: UUID,
      merchantId: UUID,
      paymentDate: Instant,
      createdAt: Instant
    ) = Disbursement(id, merchantId, paymentDate, createdAt)
  }

  fun id() = id
  fun merchantId() = merchantId
  fun paymentDate() = paymentDate
  fun createdAt() = createdAt
}
