package org.egualpam.contexts.payment.merchant.domain

interface MerchantRepository {
  fun find(criteria: MerchantCriteria): List<Merchant>
  fun save(merchant: Merchant)
}
