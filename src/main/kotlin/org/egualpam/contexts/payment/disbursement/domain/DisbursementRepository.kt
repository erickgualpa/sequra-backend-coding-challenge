package org.egualpam.contexts.payment.disbursement.domain

import java.util.UUID

interface DisbursementRepository {
  fun exists(id: UUID): Boolean
  fun save(disbursement: Disbursement)
}
