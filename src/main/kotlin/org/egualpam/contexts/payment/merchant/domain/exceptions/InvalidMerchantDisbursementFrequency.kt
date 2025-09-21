package org.egualpam.contexts.payment.merchant.domain.exceptions

class InvalidMerchantDisbursementFrequency(value: String) : RuntimeException(
    "Invalid merchant disbursement frequency [$value]",
)
