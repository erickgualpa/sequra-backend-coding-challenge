package org.egualpam.contexts.payment.order.infrastructure.rest

import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrder
import org.egualpam.contexts.payment.order.domain.usecases.CreateOrderCommand
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.noContent
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@Tag(name = "Create order")
@RestController
@RequestMapping("/v1/orders")
class CreateOrderController(
  private val transactionTemplate: TransactionTemplate,
  private val createOrder: CreateOrder
) {

  @PutMapping
  @ApiResponse(responseCode = "204", description = "Order created")
  fun createOrder(@RequestBody request: CreateOrderRequest): ResponseEntity<Void> {
    transactionTemplate.executeWithoutResult {
      val merchantId = UUID.fromString(request.merchantId)
      val command = CreateOrderCommand(
          id = request.id,
          merchantId = merchantId,
          amount = request.amount,
          createdAt = request.createdAt,
      )
      createOrder.execute(command)
    }
    return noContent().build()
  }
}

data class CreateOrderRequest(
  val id: String,
  val merchantId: String,
  val amount: String,
  val createdAt: String?
)
