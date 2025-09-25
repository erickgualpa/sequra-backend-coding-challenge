package org.egualpam.contexts.payment.order.domain.usecases

import org.egualpam.contexts.payment.order.domain.Order
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.shared.domain.isoLocalDateToUTC
import java.time.Clock
import java.util.UUID

class CreateOrder(
  private val repository: OrderRepository,
  private val clock: Clock
) {
  fun execute(command: CreateOrderCommand) {
    val id = command.id

    if (repository.exists(id)) return

    val createdAt = command.createdAt?.let { isoLocalDateToUTC(it) } ?: clock.instant()

    val order = Order.create(
        id = id,
        merchantId = command.merchantId,
        amount = command.amount,
        createdAt = createdAt,
    )
    repository.save(order)
  }
}

data class CreateOrderCommand(
  val id: String,
  val merchantId: UUID,
  val amount: String,
  val createdAt: String?
)
