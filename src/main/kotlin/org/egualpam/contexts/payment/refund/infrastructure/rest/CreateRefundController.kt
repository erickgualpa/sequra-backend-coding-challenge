package org.egualpam.contexts.payment.refund.infrastructure.rest

import org.egualpam.contexts.payment.refund.domain.usecases.CreateRefund
import org.egualpam.contexts.payment.refund.domain.usecases.CreateRefundCommand
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.noContent
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/v1/refunds")
class CreateRefundController(
  private val transactionTemplate: TransactionTemplate,
  private val createRefund: CreateRefund
) {

  @PutMapping
  fun createRefund(@RequestBody request: CreateRefundRequest): ResponseEntity<Void> {
    transactionTemplate.executeWithoutResult {
      val refundId = UUID.fromString(request.id)
      val command = CreateRefundCommand(
          id = refundId,
          orderId = request.orderId,
          amount = request.amount,
          createdAt = request.createdAt,
      )
      createRefund.execute(command)
    }
    return noContent().build()
  }
}

data class CreateRefundRequest(
  val id: String,
  val orderId: String,
  val amount: String,
  val createdAt: String?
)
