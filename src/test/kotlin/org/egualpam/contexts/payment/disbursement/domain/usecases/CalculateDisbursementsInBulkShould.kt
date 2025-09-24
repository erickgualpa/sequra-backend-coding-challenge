package org.egualpam.contexts.payment.disbursement.domain.usecases

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.disbursement.domain.Disbursement
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.order.domain.exceptions.OrderNotFound
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset.UTC
import java.util.UUID
import java.util.UUID.randomUUID

class CalculateDisbursementsInBulkShould {

  companion object {
    private const val DEFAULT_CREATION_DATE = "2025-01-01T00:00:00Z"
  }

  @Test
  fun `calculate disbursements in bulk when merchant disbursement frequency is WEEKLY`() {
    // Given
    val merchantId = randomUUID()
    val merchantLiveOn = Instant.parse("2024-01-01T00:00:00Z") // Monday
    val merchantDisbursementFrequency = "WEEKLY"

    val orderId = randomUUID().toString()
    val orderAmountInCents = BigInteger("10229")
    val orderCommissionFee = BigDecimal("0.95")
    val orderCommissionFeeAmountInCents = BigInteger("97")
    val orderCreatedAt = Instant.parse("2025-01-01T00:00:00Z") // Wednesday

    val orders = setOf(
        CalculateDisbursementsInBulkCommand.Order(
            id = orderId,
            createdAt = orderCreatedAt,
        ),
    )

    val orderRepository = mock<OrderRepository> {
      on { find(orderId) } doReturn Order.load(
          id = orderId,
          merchantId = merchantId,
          amountInCents = orderAmountInCents,
          commissionFee = orderCommissionFee,
          commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
          createdAt = orderCreatedAt,
          disbursementId = null,
      )
    }
    val disbursementRepository = mock<DisbursementRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CalculateDisbursementsInBulk(orderRepository, disbursementRepository, clock)

    // When
    val command = CalculateDisbursementsInBulkCommand(
        merchantId = merchantId,
        merchantLiveOn = merchantLiveOn,
        merchantDisbursementFrequency = merchantDisbursementFrequency,
        orders = orders,
    )
    testee.execute(command)

    // Then
    val expectedPaymentDate = Instant.parse("2025-01-06T08:00:00Z")
    val expectedDisbursementId = UUID.nameUUIDFromBytes(
        "${merchantId}__${expectedPaymentDate}".toByteArray(),
    )
    val expectedDisbursement = Disbursement.load(
        id = expectedDisbursementId,
        merchantId = merchantId,
        paymentDate = expectedPaymentDate,
        merchantAmount = BigInteger("10132"),
        commissionFeeAmount = BigInteger("97"),
        createdAt = Instant.parse(DEFAULT_CREATION_DATE),
    )
    argumentCaptor<Disbursement> {
      verify(disbursementRepository).save(capture())
      assertThat(firstValue).usingRecursiveComparison().isEqualTo(expectedDisbursement)
    }

    val expectedOrder = Order.load(
        id = orderId,
        merchantId = merchantId,
        amountInCents = orderAmountInCents,
        commissionFee = orderCommissionFee,
        commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
        createdAt = orderCreatedAt,
        disbursementId = expectedDisbursementId,
    )
    argumentCaptor<List<Order>> {
      verify(orderRepository).save(capture())
      assertThat(firstValue).hasSize(1).first().satisfies(
          {
            assertThat(it).usingRecursiveComparison().isEqualTo(expectedOrder)
          },
      )
    }
  }

  @Test
  fun `calculate disbursements in bulk when merchant disbursement frequency is DAILY`() {
    // Given
    val merchantId = randomUUID()
    val merchantLiveOn = Instant.parse("2024-01-01T00:00:00Z") // Monday
    val merchantDisbursementFrequency = "DAILY"

    val orderId = randomUUID().toString()
    val orderAmountInCents = BigInteger("10229")
    val orderCommissionFee = BigDecimal("0.95")
    val orderCommissionFeeAmountInCents = BigInteger("97")
    val orderCreatedAt = Instant.parse("2025-01-01T00:00:00Z") // Wednesday

    val orders = setOf(
        CalculateDisbursementsInBulkCommand.Order(
            id = orderId,
            createdAt = orderCreatedAt,
        ),
    )

    val orderRepository = mock<OrderRepository> {
      on { find(orderId) } doReturn Order.load(
          id = orderId,
          merchantId = merchantId,
          amountInCents = orderAmountInCents,
          commissionFee = orderCommissionFee,
          commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
          createdAt = orderCreatedAt,
          disbursementId = null,
      )
    }
    val disbursementRepository = mock<DisbursementRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CalculateDisbursementsInBulk(orderRepository, disbursementRepository, clock)

    // When
    val command = CalculateDisbursementsInBulkCommand(
        merchantId = merchantId,
        merchantLiveOn = merchantLiveOn,
        merchantDisbursementFrequency = merchantDisbursementFrequency,
        orders = orders,
    )
    testee.execute(command)

    // Then
    val expectedPaymentDate = orderCreatedAt.atZone(UTC).withHour(8).toInstant()
    val expectedDisbursementId = UUID.nameUUIDFromBytes(
        "${merchantId}__${expectedPaymentDate}".toByteArray(),
    )

    val expectedOrder = Order.load(
        id = orderId,
        merchantId = merchantId,
        amountInCents = orderAmountInCents,
        commissionFee = orderCommissionFee,
        commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
        createdAt = orderCreatedAt,
        disbursementId = expectedDisbursementId,
    )
    argumentCaptor<List<Order>> {
      verify(orderRepository).save(capture())
      assertThat(firstValue).hasSize(1).first().satisfies(
          {
            assertThat(it).usingRecursiveComparison().isEqualTo(expectedOrder)
          },
      )
    }
  }

  @Test
  fun `calculate disbursement when order is created after disbursement payment hour and frequency is DAILY`() {
    // Given
    val merchantId = randomUUID()
    val merchantLiveOn = Instant.parse("2024-01-01T00:00:00Z") // Monday
    val merchantDisbursementFrequency = "DAILY"

    val orderId = randomUUID().toString()
    val orderAmountInCents = BigInteger("10229")
    val orderCommissionFee = BigDecimal("0.95")
    val orderCommissionFeeAmountInCents = BigInteger("97")
    val orderCreatedAt =
        Instant.parse("2025-01-01T08:00:01Z") // Wednesday after disbursement payment hour

    val orders = setOf(
        CalculateDisbursementsInBulkCommand.Order(
            id = orderId,
            createdAt = orderCreatedAt,
        ),
    )

    val orderRepository = mock<OrderRepository> {
      on { find(orderId) } doReturn Order.load(
          id = orderId,
          merchantId = merchantId,
          amountInCents = orderAmountInCents,
          commissionFee = orderCommissionFee,
          commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
          createdAt = orderCreatedAt,
          disbursementId = null,
      )
    }
    val disbursementRepository = mock<DisbursementRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CalculateDisbursementsInBulk(orderRepository, disbursementRepository, clock)

    // When
    val command = CalculateDisbursementsInBulkCommand(
        merchantId = merchantId,
        merchantLiveOn = merchantLiveOn,
        merchantDisbursementFrequency = merchantDisbursementFrequency,
        orders = orders,
    )
    testee.execute(command)

    // Then
    val expectedPaymentDate = Instant.parse("2025-01-02T08:00:00Z")

    val expectedDisbursementId = UUID.nameUUIDFromBytes(
        "${merchantId}__${expectedPaymentDate}".toByteArray(),
    )

    argumentCaptor<Disbursement> {
      verify(disbursementRepository).save(capture())
      assertThat(firstValue.paymentDate()).isEqualTo(expectedPaymentDate)
    }

    argumentCaptor<List<Order>> {
      verify(orderRepository).save(capture())
      assertThat(firstValue).hasSize(1).first().satisfies(
          {
            assertThat(it.disbursementId()).isEqualTo(expectedDisbursementId)
          },
      )
    }
  }

  @Test
  fun `calculate disbursement when order is created after disbursement payment hour and frequency is WEEKLY`() {
    // Given
    val merchantId = randomUUID()
    val merchantLiveOn = Instant.parse("2024-01-01T00:00:00Z") // Monday
    val merchantDisbursementFrequency = "WEEKLY"

    val orderId = randomUUID().toString()
    val orderAmountInCents = BigInteger("10229")
    val orderCommissionFee = BigDecimal("0.95")
    val orderCommissionFeeAmountInCents = BigInteger("97")
    val orderCreatedAt =
        Instant.parse("2025-01-06T08:00:01Z") // Wednesday after disbursement payment hour

    val orders = setOf(
        CalculateDisbursementsInBulkCommand.Order(
            id = orderId,
            createdAt = orderCreatedAt,
        ),
    )

    val orderRepository = mock<OrderRepository> {
      on { find(orderId) } doReturn Order.load(
          id = orderId,
          merchantId = merchantId,
          amountInCents = orderAmountInCents,
          commissionFee = orderCommissionFee,
          commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
          createdAt = orderCreatedAt,
          disbursementId = null,
      )
    }
    val disbursementRepository = mock<DisbursementRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CalculateDisbursementsInBulk(orderRepository, disbursementRepository, clock)

    // When
    val command = CalculateDisbursementsInBulkCommand(
        merchantId = merchantId,
        merchantLiveOn = merchantLiveOn,
        merchantDisbursementFrequency = merchantDisbursementFrequency,
        orders = orders,
    )
    testee.execute(command)

    // Then
    val expectedPaymentDate = Instant.parse("2025-01-13T08:00:00Z")

    val expectedDisbursementId = UUID.nameUUIDFromBytes(
        "${merchantId}__${expectedPaymentDate}".toByteArray(),
    )

    argumentCaptor<Disbursement> {
      verify(disbursementRepository).save(capture())
      assertThat(firstValue.paymentDate()).isEqualTo(expectedPaymentDate)
    }

    argumentCaptor<List<Order>> {
      verify(orderRepository).save(capture())
      assertThat(firstValue).hasSize(1).first().satisfies(
          {
            assertThat(it.disbursementId()).isEqualTo(expectedDisbursementId)
          },
      )
    }
  }

  @Test
  fun `update disbursement when is already present in repository`() {
    // Given
    val merchantId = randomUUID()
    val merchantLiveOn = Instant.parse("2024-01-01T00:00:00Z") // Monday
    val merchantDisbursementFrequency = "WEEKLY"

    val orderId = randomUUID().toString()
    val orderAmountInCents = BigInteger("10229")
    val orderCommissionFee = BigDecimal("0.95")
    val orderCommissionFeeAmountInCents = BigInteger("97")
    val orderCreatedAt = Instant.parse("2025-01-01T00:00:00Z") // Wednesday

    val expectedPaymentDate = Instant.parse("2025-01-06T08:00:00Z")
    val expectedDisbursementId = UUID.nameUUIDFromBytes(
        "${merchantId}__${expectedPaymentDate}".toByteArray(),
    )

    val orders = setOf(
        CalculateDisbursementsInBulkCommand.Order(
            id = orderId,
            createdAt = orderCreatedAt,
        ),
    )

    val orderRepository = mock<OrderRepository> {
      on { find(orderId) } doReturn Order.load(
          id = orderId,
          merchantId = merchantId,
          amountInCents = orderAmountInCents,
          commissionFee = orderCommissionFee,
          commissionFeeAmountInCents = orderCommissionFeeAmountInCents,
          createdAt = orderCreatedAt,
          disbursementId = null,
      )
    }
    val disbursementRepository = mock<DisbursementRepository> {
      on { find(expectedDisbursementId) } doReturn Disbursement.load(
          id = expectedDisbursementId,
          merchantId = merchantId,
          paymentDate = expectedPaymentDate,
          merchantAmount = BigInteger("72373"),
          commissionFeeAmount = BigInteger("97"),
          createdAt = Instant.parse(DEFAULT_CREATION_DATE),
      )
    }
    val clock = mock<Clock>()
    val testee = CalculateDisbursementsInBulk(orderRepository, disbursementRepository, clock)

    // When
    val command = CalculateDisbursementsInBulkCommand(
        merchantId = merchantId,
        merchantLiveOn = merchantLiveOn,
        merchantDisbursementFrequency = merchantDisbursementFrequency,
        orders = orders,
    )
    testee.execute(command)

    // Then
    argumentCaptor<Disbursement> {
      verify(disbursementRepository).save(capture())
      assertThat(firstValue.merchantAmount()).isEqualTo(BigInteger("82505"))
      assertThat(firstValue.commissionFeeAmount()).isEqualTo(BigInteger("194"))
    }
  }

  @Test
  fun `throw domain exception when order is not found`() {
    // Given
    val merchantId = randomUUID()
    val merchantLiveOn = Instant.parse("2024-01-01T00:00:00Z") // Monday
    val merchantDisbursementFrequency = "WEEKLY"

    val orderId = randomUUID().toString()

    val orders = setOf(
        CalculateDisbursementsInBulkCommand.Order(
            id = orderId,
            createdAt = Instant.parse("2025-01-01T00:00:00Z"),
        ),
    )

    val orderRepository = mock<OrderRepository> {
      on { find(orderId) } doReturn null
    }
    val disbursementRepository = mock<DisbursementRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse(DEFAULT_CREATION_DATE)
    }
    val testee = CalculateDisbursementsInBulk(orderRepository, disbursementRepository, clock)

    // When
    val command = CalculateDisbursementsInBulkCommand(
        merchantId = merchantId,
        merchantLiveOn = merchantLiveOn,
        merchantDisbursementFrequency = merchantDisbursementFrequency,
        orders = orders,
    )
    val exception = assertThrows<OrderNotFound> { testee.execute(command) }

    // Then
    assertThat(exception).hasMessage("Order with id [$orderId] not found")
  }
}
