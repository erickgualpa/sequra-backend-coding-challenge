package org.egualpam.contexts.payment.merchant.domain.usecases

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.merchant.domain.Merchant
import org.egualpam.contexts.payment.merchant.domain.MerchantDisbursementFrequency
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.merchant.domain.exceptions.InvalidMerchantDisbursementFrequency
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.util.UUID.randomUUID

class CreateMerchantShould {

  companion object {
    private const val DEFAULT_CREATION_DATE = "2023-01-01T00:00:00Z"
  }

  @ValueSource(strings = ["DAILY", "WEEKLY"])
  @ParameterizedTest
  fun `create merchant with disbursement frequency`(disbursementFrequency: String) {
    val id = randomUUID()
    val reference = "merchant-reference"
    val email = "merchant@email.com"
    val liveOn = "2023-01-01"
    val minimumMonthlyFee = "15.00"

    val repository = mock<MerchantRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CreateMerchant(repository, clock)

    val command = CreateMerchantCommand(
        id = id,
        reference = reference,
        email = email,
        liveOn = liveOn,
        disbursementFrequency = disbursementFrequency,
        minimumMonthlyFee = minimumMonthlyFee,
    )
    testee.execute(command)

    val expected = Merchant.load(
        id = id,
        reference = reference,
        email = email,
        liveOn = Instant.parse("2023-01-01T00:00:00Z"),
        disbursementFrequency = MerchantDisbursementFrequency.valueOf(disbursementFrequency),
        minimumMonthlyFeeInCents = BigInteger("1500"),
        createdAt = Instant.parse(DEFAULT_CREATION_DATE),
    )

    argumentCaptor<Merchant> {
      verify(repository).save(capture())
      assertThat(firstValue).usingRecursiveComparison().isEqualTo(expected)
    }
  }

  @Test
  fun `throw domain exception when disbursement frequency is invalid`() {
    val id = randomUUID()
    val reference = "merchant-reference"
    val email = "merchant@email.com"
    val liveOn = "2023-01-01"
    val disbursementFrequency = "INVALID"
    val minimumMonthlyFee = "15.00"

    val repository = mock<MerchantRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CreateMerchant(repository, clock)

    val command = CreateMerchantCommand(
        id = id,
        reference = reference,
        email = email,
        liveOn = liveOn,
        disbursementFrequency = disbursementFrequency,
        minimumMonthlyFee = minimumMonthlyFee,
    )
    val exception =
        assertThrows<InvalidMerchantDisbursementFrequency> { testee.execute(command) }

    assertThat(exception)
        .hasMessage("Invalid merchant disbursement frequency [$disbursementFrequency]")

    verify(repository, never()).save(any<Merchant>())
  }
}
