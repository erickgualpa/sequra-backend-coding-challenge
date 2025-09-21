package org.egualpam.contexts.payment.shared.infrastructure.configuration

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext

class AppIT : AbstractIntegrationTest() {

  @Autowired
  private lateinit var context: ApplicationContext

  @Test
  fun `app context is available`() {
    assertNotNull(context)
  }
}
