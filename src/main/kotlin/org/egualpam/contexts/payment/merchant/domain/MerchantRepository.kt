package org.egualpam.contexts.payment.merchant.domain

interface MerchantRepository {
  fun save(merchant: Merchant)
}
