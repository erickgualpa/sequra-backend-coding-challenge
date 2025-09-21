package org.egualpam.contexts.payment.shared.configuration

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.test.context.ActiveProfiles

@ActiveProfiles("integration-test")
@SpringBootTest(classes = [App::class], webEnvironment = RANDOM_PORT)
abstract class AbstractIntegrationTest {
}