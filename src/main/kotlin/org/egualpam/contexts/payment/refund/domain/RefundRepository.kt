package org.egualpam.contexts.payment.refund.domain

interface RefundRepository {
  fun find(criteria: RefundCriteria): List<Refund>
  fun save(refund: Refund)
  fun save(refunds: List<Refund>)
}
