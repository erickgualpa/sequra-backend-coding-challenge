package org.egualpam.contexts.payment.report.domain.usecases

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.math.BigInteger
import java.time.Clock
import java.time.Instant

class GetYearlyReportShould {

  @ParameterizedTest
  @ValueSource(booleans = [true, false])
  fun `return empty report when year first month has not ended yet`(audited: Boolean) {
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
    val report = testee.execute(query)

    val expected = YearlyReportDto(
        year = year,
        disbursementCount = 0,
        amount = BigInteger.ZERO,
        merchantAmount = BigInteger.ZERO,
        commissionFeesAmount = BigInteger.ZERO,
        monthlyFeesChargedCount = 0,
        monthlyFeesChargedAmount = BigInteger.ZERO,
    )
    assertThat(report).usingRecursiveComparison().isEqualTo(expected)
  }
}
