package org.egualpam.contexts.payment.shared.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter.ISO_LOCAL_DATE

fun isoLocalDateToUTC(value: String): Instant =
    LocalDate.parse(value, ISO_LOCAL_DATE)
        .atStartOfDay()
        .toInstant(ZoneOffset.UTC)
