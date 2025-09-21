package org.egualpam.contexts.payment.order.domain.usecases

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.verify
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.util.UUID.randomUUID

class CreateOrderShould {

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
        createdAt = Instant.parse("2023-01-01T00:00:00Z"),
    )
    argumentCaptor<Order> {
      verify(repository).save(capture())
      assertThat(firstValue).usingRecursiveComparison().isEqualTo(expected)
    }
  }
}
