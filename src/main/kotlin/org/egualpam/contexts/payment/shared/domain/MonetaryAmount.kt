package org.egualpam.contexts.payment.shared.domain

import org.egualpam.contexts.payment.shared.domain.exceptions.InvalidMonetaryAmount
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

data class MonetaryAmount(val value: BigInteger) {
  companion object {

    private const val PRECISION_DIGITS = 2

    fun fromDecimalString(
      value: String
    ): MonetaryAmount {
      val bigDecimalValue = try {
        value.toBigDecimal()
      } catch (_: NumberFormatException) {
        throw InvalidMonetaryAmount(value)
      }

      if (bigDecimalValue < BigDecimal.ZERO) {
        throw InvalidMonetaryAmount(value)
      }

      return bigDecimalValue
          .movePointRight(PRECISION_DIGITS)
          .toBigInteger()
          .let { MonetaryAmount(it) }
    }

    fun toDecimalString(
      value: BigInteger
    ) = value.toBigDecimal().movePointLeft(PRECISION_DIGITS).toString()
  }

  fun isGreaterThanOrEqualTo(amount: MonetaryAmount) = this.value >= amount.value
  fun isLessThan(amount: MonetaryAmount) = this.value < amount.value

  fun percentageOf(percent: BigDecimal): MonetaryAmount {
    val percentageFactor = percent.movePointLeft(2)
    return this.value.toBigDecimal()
        .multiply(percentageFactor)
        .setScale(0, RoundingMode.HALF_UP)
        .toBigInteger()
        .let { MonetaryAmount(it) }
  }

  fun add(amount: MonetaryAmount) = MonetaryAmount(this.value.add(amount.value))
  fun subtract(amount: MonetaryAmount) = MonetaryAmount(this.value.subtract(amount.value))
}
