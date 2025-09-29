package org.egualpam.contexts.payment.shared.domain.exceptions

class InvalidMonetaryAmount(value: String) : RuntimeException("Invalid monetary amount [$value]")
