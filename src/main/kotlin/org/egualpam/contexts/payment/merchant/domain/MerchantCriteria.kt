package org.egualpam.contexts.payment.merchant.domain

import org.egualpam.contexts.payment.shared.domain.DateRange

data class MerchantCriteria(
  val liveOn: DateRange,
)
