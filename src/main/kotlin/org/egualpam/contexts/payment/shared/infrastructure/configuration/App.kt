package org.egualpam.contexts.payment.shared.infrastructure.configuration

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = [
      // Merchant
      "org.egualpam.contexts.payment.merchant.infrastructure.configuration",
      // Order
      "org.egualpam.contexts.payment.order.infrastructure.configuration",
      "org.egualpam.contexts.payment.order.infrastructure.rest",
      // Disbursement
      "org.egualpam.contexts.payment.disbursement.infrastructure.configuration",
      // Refund
      "org.egualpam.contexts.payment.refund.infrastructure.configuration",
      "org.egualpam.contexts.payment.refund.infrastructure.rest",
      // Report
      "org.egualpam.contexts.payment.report.infrastructure.configuration",
      "org.egualpam.contexts.payment.report.infrastructure.rest",
      // Shared
      "org.egualpam.contexts.payment.shared.infrastructure.configuration",
      "org.egualpam.contexts.payment.shared.infrastructure.rest",
    ],
)
class App

fun main(args: Array<String>) {
  runApplication<App>(*args)
}
