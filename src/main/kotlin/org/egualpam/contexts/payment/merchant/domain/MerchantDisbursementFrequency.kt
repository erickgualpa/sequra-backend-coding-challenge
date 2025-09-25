package org.egualpam.contexts.payment.merchant.domain

import org.egualpam.contexts.payment.merchant.domain.exceptions.InvalidMerchantDisbursementFrequency

enum class MerchantDisbursementFrequency {
  WEEKLY,
  DAILY;

  companion object {
    fun from(value: String): MerchantDisbursementFrequency {
      return entries.firstOrNull { it.name == value }
        ?: throw InvalidMerchantDisbursementFrequency(value)
    }
  }

  fun isWeekly(): Boolean = this == WEEKLY
}
