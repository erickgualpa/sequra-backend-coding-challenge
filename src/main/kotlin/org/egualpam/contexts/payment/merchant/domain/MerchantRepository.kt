package org.egualpam.contexts.payment.merchant.domain

import java.util.UUID

interface MerchantRepository {
  fun find(id: UUID): Merchant?
  fun save(merchant: Merchant)
}
