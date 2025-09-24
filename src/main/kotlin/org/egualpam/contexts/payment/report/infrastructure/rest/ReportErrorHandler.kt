package org.egualpam.contexts.payment.report.infrastructure.rest

import org.egualpam.contexts.payment.report.domain.exceptions.InvalidReportRequested
import org.slf4j.LoggerFactory.getLogger
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.badRequest
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler

@ControllerAdvice("org.egualpam.contexts.payment.report.infrastructure.rest")
class ReportErrorHandler {

  private val logger = getLogger(this::class.java)

  @ExceptionHandler(InvalidReportRequested::class)
  fun on(e: InvalidReportRequested): ResponseEntity<Void> {
    logger.warn(e.message)
    return badRequest().build()
  }
}
