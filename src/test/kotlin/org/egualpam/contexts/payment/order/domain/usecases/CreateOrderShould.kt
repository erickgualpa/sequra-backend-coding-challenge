package org.egualpam.contexts.payment.order.domain.usecases

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.util.UUID.randomUUID

class CreateOrderShould {

  @Test
  fun `not create order when already exists`() {
    val orderId = "e653f3e14bc4"

    val repository = mock<OrderRepository> {
      on { exists(orderId) } doReturn true
    }
    val clock = mock<Clock>()
    val testee = CreateOrder(repository, clock)

    val command = CreateOrderCommand(
        id = orderId,
        merchantId = randomUUID(),
        amount = "102.29",
        createdAt = "2023-01-01",
    )
    testee.execute(command)

    verify(repository, never()).save(any<Order>())
  }

  @Test
  fun `create order`() {
    val orderId = "e653f3e14bc4"
    val merchantId = randomUUID()
    val amount = "102.29"
    val createdAt = "2023-01-01"

    val repository = mock<OrderRepository>()
    val clock = mock<Clock>()
    val testee = CreateOrder(repository, clock)

    val command = CreateOrderCommand(
        id = orderId,
        merchantId = merchantId,
        amount = amount,
        createdAt = createdAt,
    )
    testee.execute(command)


    val expected = Order.load(
        id = orderId,
        merchantId = merchantId,
        amountInCents = BigInteger("10229"),
        commissionFee = BigDecimal("0.95"),
        commissionFeeAmountInCents = BigInteger("97"),
        createdAt = Instant.parse("2023-01-01T00:00:00Z"),
        disbursementId = null,
    )
    argumentCaptor<Order> {
      verify(repository).save(capture())
      assertThat(firstValue).usingRecursiveComparison().isEqualTo(expected)
    }
  }

  @ValueSource(strings = ["50.00", "100.50", "299.99"])
  @ParameterizedTest
  fun `create order with 0 dot 95 percent of commission fee when order amount is above or equal 50 and less than 300`(
    amount: String
  ) {
    val repository = mock<OrderRepository>()
    val clock = mock<Clock>()
    val testee = CreateOrder(repository, clock)

    val command = CreateOrderCommand(
        id = "e653f3e14bc4",
        merchantId = randomUUID(),
        amount = amount,
        createdAt = "2023-01-01",
    )
    testee.execute(command)


    argumentCaptor<Order> {
      verify(repository, times(1)).save(capture())
      assertThat(firstValue.commissionFee()).isEqualTo(BigDecimal("0.95"))
    }
  }

  @Test
  fun `create order with 1 percent of commission fee when order amount is below 50`() {
    val amount = "49.99"

    val repository = mock<OrderRepository>()
    val clock = mock<Clock>()
    val testee = CreateOrder(repository, clock)

    val command = CreateOrderCommand(
        id = "e653f3e14bc4",
        merchantId = randomUUID(),
        amount = amount,
        createdAt = "2023-01-01",
    )
    testee.execute(command)


    argumentCaptor<Order> {
      verify(repository, times(1)).save(capture())
      assertThat(firstValue.commissionFee()).isEqualTo(BigDecimal("1.00"))
      assertThat(firstValue.commissionFeeAmountInCents()).isEqualTo(BigInteger("50"))
    }
  }

  @Test
  fun `create order with 0 dot 85 percent of commission fee when order amount is above or equal 300`() {
    val amount = "300.00"

    val repository = mock<OrderRepository>()
    val clock = mock<Clock>()
    val testee = CreateOrder(repository, clock)

    val command = CreateOrderCommand(
        id = "e653f3e14bc4",
        merchantId = randomUUID(),
        amount = amount,
        createdAt = "2023-01-01",
    )
    testee.execute(command)


    argumentCaptor<Order> {
      verify(repository, times(1)).save(capture())
      assertThat(firstValue.commissionFee()).isEqualTo(BigDecimal("0.85"))
      assertThat(firstValue.commissionFeeAmountInCents()).isEqualTo(BigInteger("255"))
    }
  }
}
