package org.egualpam.contexts.payment.disbursement.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateOrderDisbursementsInBulk
import org.egualpam.contexts.payment.disbursement.domain.usecases.CalculateRefundDisbursementsInBulk
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.refund.domain.RefundRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class DisbursementDomainConfiguration {

  @Bean
  fun calculateDisbursementsInBulk(
    orderRepository: OrderRepository,
    disbursementRepository: DisbursementRepository,
    clock: Clock,
  ) = CalculateOrderDisbursementsInBulk(
      orderRepository,
      disbursementRepository,
      clock,
  )

  @Bean
  fun calculateRefundDisbursementsInBulk(
    refundRepository: RefundRepository,
    orderRepository: OrderRepository,
    disbursementRepository: DisbursementRepository,
    clock: Clock,
  ) = CalculateRefundDisbursementsInBulk(
      refundRepository,
      orderRepository,
      disbursementRepository,
      clock,
  )
}
