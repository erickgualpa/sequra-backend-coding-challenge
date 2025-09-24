package org.egualpam.contexts.payment.merchant.domain.exceptions

import java.util.UUID

class MerchantNotFound(id: UUID) : RuntimeException(
    "Merchant with id [$id] not found",
)
