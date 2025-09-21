package org.egualpam.contexts.payment.shared.configuration

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = [
    ],
)
class App

fun main(args: Array<String>) {
    runApplication<App>(*args)
}
