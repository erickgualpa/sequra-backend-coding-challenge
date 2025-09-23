package org.egualpam.contexts.payment.disbursement.domain

import java.util.UUID

interface DisbursementRepository {
  fun exists(id: UUID): Boolean
  fun find(criteria: DisbursementCriteria): List<Disbursement>
  fun save(disbursement: Disbursement)
}
