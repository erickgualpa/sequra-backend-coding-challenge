package org.egualpam.contexts.payment.shared.infrastructure.configuration

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = [
      "org.egualpam.contexts.payment.merchant.infrastructure.configuration",
      "org.egualpam.contexts.payment.order.infrastructure.configuration",
      "org.egualpam.contexts.payment.order.infrastructure.rest",
      "org.egualpam.contexts.payment.disbursement.infrastructure.configuration",
      "org.egualpam.contexts.payment.report.infrastructure.configuration",
      "org.egualpam.contexts.payment.report.infrastructure.rest",
      "org.egualpam.contexts.payment.shared.infrastructure.configuration",
      "org.egualpam.contexts.payment.shared.infrastructure.rest",
    ],
)
class App

fun main(args: Array<String>) {
  runApplication<App>(*args)
}
