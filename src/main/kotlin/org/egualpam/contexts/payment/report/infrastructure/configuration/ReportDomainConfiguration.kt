package org.egualpam.contexts.payment.report.infrastructure.configuration

import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.report.domain.usecases.GetAuditedYearlyReport
import org.egualpam.contexts.payment.report.domain.usecases.GetYearlyReport
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class ReportDomainConfiguration {

  @Bean
  fun getAuditedYearlyReport(
    merchantRepository: MerchantRepository,
    disbursementRepository: DisbursementRepository,
    ordersRepository: OrderRepository,
    clock: Clock,
  ) = GetAuditedYearlyReport(
      merchantRepository,
      disbursementRepository,
      ordersRepository,
      clock,
  )

  @Bean
  fun getYearlyReport(
    merchantRepository: MerchantRepository,
    disbursementRepository: DisbursementRepository,
    clock: Clock,
  ) = GetYearlyReport(
      merchantRepository,
      disbursementRepository,
      clock,
  )
}
