package org.egualpam.contexts.payment.disbursement.domain

import java.util.UUID

// TODO: Consider using data range filter instead
// TODO: Consider renaming to avoid ambiguity between payment date and creation date
data class DisbursementCriteria(
  val year: Int? = null,
  val merchantId: UUID? = null,
)
