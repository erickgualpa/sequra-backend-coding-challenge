package org.egualpam.contexts.payment.shared.infrastructure.rest

import org.slf4j.LoggerFactory.getLogger
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.internalServerError
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler

@ControllerAdvice
class ErrorHandler {

  private val logger = getLogger(this::class.java)

  @ExceptionHandler(Exception::class)
  fun on(cause: Exception): ResponseEntity<Void> {
    logger.error("Error processing request", cause)
    return internalServerError().build()
  }
}
