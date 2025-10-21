package org.egualpam.contexts.payment.refund.domain.exceptions

import java.util.UUID

class RefundsNotFound(ids: Set<UUID>) : RuntimeException("Refunds with ids $ids not found")
