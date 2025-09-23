package org.egualpam.contexts.payment.report.domain.usecases

import org.egualpam.contexts.payment.disbursement.domain.DisbursementCriteria
import org.egualpam.contexts.payment.disbursement.domain.DisbursementRepository
import org.egualpam.contexts.payment.order.domain.OrderCriteria
import org.egualpam.contexts.payment.order.domain.OrderRepository
import java.math.BigInteger

class GetYearlyReport(
  private val disbursementRepository: DisbursementRepository,
  private val orderRepository: OrderRepository
) {
  fun execute(query: GetYearlyReportQuery): YearlyReportDto {
    val year = query.year

    val disbursementCriteria = DisbursementCriteria(year)
    val disbursements = disbursementRepository.find(disbursementCriteria)

    var amountDisbursedInCents = BigInteger.ZERO
    var amountDisbursedWithoutFeesInCents = BigInteger.ZERO
    var feesAmountInCents = BigInteger.ZERO

    disbursements.forEach { disbursement ->
      val orderCriteria = OrderCriteria(disbursement.id())
      val orders = orderRepository.find(orderCriteria)

      orders.forEach { order ->
        val orderAmountInCents = order.amountInCents()

        val orderFeeAmountRaw = orderAmountInCents.toBigDecimal().multiply(
            order.commissionFee().movePointLeft(2),
        )
        val orderFeeAmount = orderFeeAmountRaw.toBigInteger()

        val amountWithoutFee = orderAmountInCents.subtract(orderFeeAmount)

        amountDisbursedInCents = amountDisbursedInCents.add(orderAmountInCents)
        feesAmountInCents = feesAmountInCents.add(orderFeeAmount)
        amountDisbursedWithoutFeesInCents =
            amountDisbursedWithoutFeesInCents.add(amountWithoutFee)
      }
    }

    return YearlyReportDto(
        year = year,
        disbursements = disbursements.size,
        amountDisbursedInCents = amountDisbursedInCents,
        amountDisbursedWithoutFeesInCents = amountDisbursedWithoutFeesInCents,
        feesAmountInCents = feesAmountInCents,
    )
  }
}

data class GetYearlyReportQuery(
  val year: Int
)

data class YearlyReportDto(
  val year: Int,
  val disbursements: Int,
  val amountDisbursedInCents: BigInteger,
  val amountDisbursedWithoutFeesInCents: BigInteger,
  val feesAmountInCents: BigInteger
)
