package org.egualpam.contexts.payment.order.domain.exceptions

class OrderNotFound(id: String) : RuntimeException("Order with id [$id] not found")
