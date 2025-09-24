package org.egualpam.contexts.payment.shared.domain

import java.math.BigInteger

data class MonetaryAmount(val value: BigInteger) {
  companion object {

    private const val PRECISION_DIGITS = 2

    fun fromDecimalString(
      value: String
    ) = value.toBigDecimal()
        .movePointRight(PRECISION_DIGITS)
        .toBigInteger()
        .let { MonetaryAmount(it) }

    fun toDecimalString(
      value: BigInteger
    ) = value.toBigDecimal().movePointLeft(PRECISION_DIGITS).toString()
  }

  fun isGreaterThanOrEqualTo(amount: MonetaryAmount) = this.value >= amount.value
  fun isLessThan(amount: MonetaryAmount) = this.value < amount.value
}
