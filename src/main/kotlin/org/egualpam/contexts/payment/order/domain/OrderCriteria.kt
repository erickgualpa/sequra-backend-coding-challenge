package org.egualpam.contexts.payment.order.domain

import java.util.UUID

data class OrderCriteria(
  val ids: Set<String>? = null,
  val disbursementId: UUID? = null
)
