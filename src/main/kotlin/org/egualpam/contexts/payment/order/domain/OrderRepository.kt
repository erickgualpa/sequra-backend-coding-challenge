package org.egualpam.contexts.payment.order.domain

interface OrderRepository {
  fun save(order: Order)
}
