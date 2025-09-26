package org.egualpam.contexts.payment.shared.domain

import java.time.Instant

data class DateRange(
  val from: Instant? = null,
  val to: Instant? = null
)
