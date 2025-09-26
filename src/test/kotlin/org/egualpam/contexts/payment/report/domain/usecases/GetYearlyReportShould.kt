package org.egualpam.contexts.payment.report.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.egualpam.contexts.payment.report.domain.exceptions.InvalidReportRequested
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.time.Clock
import java.time.Instant

class GetYearlyReportShould {

  @ParameterizedTest
  @ValueSource(booleans = [true, false])
  fun `throw domain exception when year first month has not ended yet`(audited: Boolean) {
    val year = 2025

    val merchantRepository = mock<MerchantRepository>()
    val disbursementRepository = mock<DisbursementRepository>()
    val orderRepository = mock<OrderRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse("$year-01-01T00:00:00Z")
    }
    val testee = GetYearlyReport(
        merchantRepository,
        disbursementRepository,
        orderRepository,
        clock,
    )

    val query = GetYearlyReportQuery(audited, year)
    assertThrows<InvalidReportRequested> { testee.execute(query) }
  }
}
