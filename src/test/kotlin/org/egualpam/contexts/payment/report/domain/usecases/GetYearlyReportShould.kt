package org.egualpam.contexts.payment.report.domain.usecases

import org.assertj.core.api.Assertions.assertThat
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.merchant.domain.MerchantRepository
import org.egualpam.contexts.payment.order.domain.OrderRepository
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.math.BigInteger
import java.time.Clock
import java.time.Instant

class GetYearlyReportShould {

  @Test
  fun `return empty report when year first month has not ended yet`() {
    val year = 2025

    val merchantRepository = mock<MerchantRepository>()
    val disbursementRepository = mock<DisbursementRepository>()
    val orderRepository = mock<OrderRepository>()
    val clock = mock<Clock> {
      on { instant() } doReturn Instant.parse("$year-01-01T00:00:00Z")
    }
    val testee = GetAuditedYearlyReport(
        merchantRepository,
        disbursementRepository,
        orderRepository,
        clock,
    )

    val query = GetAuditedYearlyReportQuery(year)
    val report = testee.execute(query)

    val expected = AuditedYearlyReportDto(
        year = year,
        disbursementCount = 0,
        amountDisbursedInCents = BigInteger.ZERO,
        amountDisbursedWithoutFeesInCents = BigInteger.ZERO,
        feesAmountInCents = BigInteger.ZERO,
        monthlyFeesChargedCount = 0,
        monthlyFeesChargedAmountInCents = BigInteger.ZERO,
    )
    assertThat(report).usingRecursiveComparison().isEqualTo(expected)
  }
}
