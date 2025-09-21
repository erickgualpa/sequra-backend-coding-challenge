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

    private const val PRECISION_DIGITS = 2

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
      val amountInCents = scaledToCents(amount)

      val commissionFee = when {
        amountInCents >= scaledToCents("50")
            && amountInCents < scaledToCents("300") -> BigDecimal("0.95")

        amountInCents >= scaledToCents("300") -> BigDecimal("0.85")

        else -> BigDecimal("1.00")
      }

      return Order(
          id = id,
          merchantId = merchantId,
          amountInCents = amountInCents,
          commissionFee = commissionFee,
          createdAt = createdAt,
      )
    }

    private fun scaledToCents(value: String): BigInteger =
        value.toBigDecimal().movePointRight(PRECISION_DIGITS).toBigInteger()
  }

  fun id() = id
  fun merchantId() = merchantId
  fun amountInCents() = amountInCents
  fun createdAt() = createdAt
  fun commissionFee() = commissionFee
}
