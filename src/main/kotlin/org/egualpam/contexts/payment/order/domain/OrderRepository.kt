package org.egualpam.contexts.payment.order.domain

interface OrderRepository {
  fun find(id: String): Order?
  fun save(order: Order)
  fun save(orders: List<Order>)
}
