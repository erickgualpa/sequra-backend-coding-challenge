package org.egualpam.contexts.payment.order.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.time.Instant
import java.util.UUID

class Order private constructor(
  private val id: String,
  private val merchantId: UUID,
  private val amountInCents: BigInteger,
  private val commissionFee: BigDecimal,
  private val createdAt: Instant
) {
  companion object {
    fun load(
      id: String,
      merchantId: UUID,
      amountInCents: BigInteger,
      commissionFee: BigDecimal,
      createdAt: Instant
    ) = Order(id, merchantId, amountInCents, commissionFee, createdAt)

    fun create(
      id: String,
      merchantId: UUID,
      amount: String,
      createdAt: Instant
    ): Order {
      val amountInCents = amount.toBigDecimal().movePointRight(2).toBigInteger()
      return Order(
          id = id,
          merchantId = merchantId,
          amountInCents = amountInCents,
          commissionFee = BigDecimal("0.95"), // TODO: Fixed, pending to add the logic to calculate commission fee
          createdAt = createdAt,
      )
    }
  }

  fun id() = id
  fun merchantId() = merchantId
  fun amountInCents() = amountInCents
  fun createdAt() = createdAt
  fun commissionFee() = commissionFee
}
