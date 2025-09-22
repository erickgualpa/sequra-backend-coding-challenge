package org.egualpam.contexts.payment.disbursement.domain

import java.util.UUID

interface DisbursementRepository {
  fun find(id: UUID): Disbursement?
  fun save(disbursement: Disbursement)
}
