package org.egualpam.contexts.payment.order.domain.exceptions

class OrdersNotFound(ids: Set<String>) : RuntimeException("Orders with ids $ids not found")
