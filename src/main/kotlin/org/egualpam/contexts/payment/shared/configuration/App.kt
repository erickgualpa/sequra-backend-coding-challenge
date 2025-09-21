package org.egualpam.contexts.payment.shared.configuration

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = [
      "org.egualpam.contexts.payment.merchant.infrastructure.configuration",
    ],
)
class App

fun main(args: Array<String>) {
  runApplication<App>(*args)
}
