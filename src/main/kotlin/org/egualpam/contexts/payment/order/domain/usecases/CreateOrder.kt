package org.egualpam.contexts.payment.order.domain.usecases

import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
import java.util.UUID

class CreateOrder(
  private val repository: OrderRepository,
  private val clock: Clock
) {
  fun execute(command: CreateOrderCommand) {
    val createdAt = command.createdAt?.let { mapCreatedAt(it) } ?: clock.instant()

    val order = Order.create(
        id = command.id,
        merchantId = command.merchantId,
        amount = command.amount,
        createdAt = createdAt,
    )
    repository.save(order)
  }

  private fun mapCreatedAt(value: String): Instant =
      LocalDate.parse(value, ISO_LOCAL_DATE)
          .atStartOfDay()
          .toInstant(ZoneOffset.UTC)
}

data class CreateOrderCommand(
  val id: String,
  val merchantId: UUID,
  val amount: String,
  val createdAt: String?
)
