package com.azimulkabir.actua.data.schedules

import com.azimulkabir.actua.model.CreditCardConfig
import com.azimulkabir.actua.model.CreditCardCycle
import com.azimulkabir.actua.model.CreditCardStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillsCalendarEngineTest {
    private val today = DayDate(2026, 9, 10)

    @Test fun calendarUsesMondayFirstAndIncludesEveryDay() {
        assertEquals(1, BillsCalendarEngine.leadingEmptyDays(2026, 9))
        assertEquals(DayDate(2026, 9, 1), BillsCalendarEngine.daysInMonth(2026, 9).first())
        assertEquals(DayDate(2026, 9, 30), BillsCalendarEngine.daysInMonth(2026, 9).last())
    }

    @Test fun recurringSchedulesProjectAllMonthlyOccurrencesAndPayments() {
        val schedule = schedule(
            nextDate = DayDate(2026, 9, 5),
            condition = ScheduleDateCondition.Recurring(
                RecurConfig(
                    RecurConfig.Frequency.MONTHLY,
                    1,
                    DayDate(2026, 9, 5),
                    patterns = listOf(RecurConfig.Pattern("day", 5), RecurConfig.Pattern("day", 20)),
                ),
            ),
            status = ScheduleStatus.PAID,
        )

        val items = BillsCalendarEngine.itemsForSchedules(
            listOf(schedule),
            mapOf("schedule" to setOf(DayDate(2026, 9, 4))),
            mapOf("category" to "Subscriptions"),
            2026,
            9,
            today,
        )

        assertEquals(listOf(5, 20), items.map { it.date.day })
        assertEquals(listOf(ScheduleStatus.PAID, ScheduleStatus.UPCOMING), items.map(BillCalendarItem::status))
        assertTrue(items.all(BillCalendarItem::isRecurring))
        assertEquals("Subscriptions", items.first().categoryName)
    }

    @Test fun earlyTodayPostMarksOccurrencePaidAfterScheduleAdvances() {
        val schedule = schedule(
            nextDate = DayDate(2026, 10, 5),
            condition = ScheduleDateCondition.Recurring(
                RecurConfig(RecurConfig.Frequency.MONTHLY, 1, DayDate(2026, 1, 5)),
            ),
            status = ScheduleStatus.UPCOMING,
            postsTransaction = true,
        )

        val items = BillsCalendarEngine.itemsForSchedules(
            listOf(schedule),
            mapOf("schedule" to setOf(DayDate(2026, 9, 1))),
            emptyMap(),
            2026,
            9,
            today,
        )

        assertEquals(listOf(DayDate(2026, 9, 5)), items.map(BillCalendarItem::date))
        assertEquals(listOf(ScheduleStatus.PAID), items.map(BillCalendarItem::status))
        assertTrue(items.none(BillCalendarItem::isCurrentOccurrence))
    }

    @Test fun oldPaymentDoesNotMarkAdvancedOccurrencePaid() {
        val schedule = schedule(
            nextDate = DayDate(2026, 10, 5),
            condition = ScheduleDateCondition.Recurring(
                RecurConfig(RecurConfig.Frequency.MONTHLY, 1, DayDate(2026, 1, 5)),
            ),
            status = ScheduleStatus.UPCOMING,
            postsTransaction = true,
        )

        val items = BillsCalendarEngine.itemsForSchedules(
            listOf(schedule),
            mapOf("schedule" to setOf(DayDate(2026, 8, 5))),
            emptyMap(),
            2026,
            9,
            today,
        )

        assertEquals(listOf(ScheduleStatus.MISSED), items.map(BillCalendarItem::status))
    }

    @Test fun summaryAndFiltersSeparateUpcomingOverdueAndPaid() {
        val items = listOf(
            item("future", 20, -1_000, ScheduleStatus.UPCOMING),
            item("late", 2, -2_000, ScheduleStatus.MISSED),
            item("paid", 5, -3_000, ScheduleStatus.PAID),
        )

        val summary = BillsCalendarEngine.summarize(items)

        assertEquals(1_000, summary.upcomingCents)
        assertEquals(2_000, summary.overdueCents)
        assertEquals(3_000, summary.paidCents)
        assertEquals(1, summary.clearedCount)
        assertEquals(listOf("late"), BillsCalendarEngine.filter(items, BillFilter.OVERDUE, null).map { it.id })
        assertEquals(listOf("future"),
            BillsCalendarEngine.filter(items, BillFilter.ALL, DayDate(2026, 9, 20)).map { it.id })
    }

    @Test fun summaryExcludesIncomeFromExpenseTotals() {
        val items = listOf(
            item("bill_future", 11, -25_000, ScheduleStatus.UPCOMING),
            item("income_future", 24, 168_200, ScheduleStatus.UPCOMING),
            item("bill_late", 2, -2_000, ScheduleStatus.MISSED),
            item("income_late", 3, 50_000, ScheduleStatus.MISSED),
            item("bill_paid", 5, -3_000, ScheduleStatus.PAID),
            item("income_paid", 6, 100_000, ScheduleStatus.PAID),
        )

        val summary = BillsCalendarEngine.summarize(items)

        assertEquals(25_000, summary.upcomingCents)
        assertEquals(2_000, summary.overdueCents)
        assertEquals(3_000, summary.paidCents)
        assertEquals(2, summary.clearedCount)
        assertEquals(6, summary.totalCount)
    }

    @Test fun payableSummaryExcludesIncomeAndComputesProgress() {
        val items = listOf(
            item("bill_1", 11, -30_000, ScheduleStatus.UPCOMING),
            item("bill_2", 12, -20_000, ScheduleStatus.MISSED),
            item("bill_3", 5, -50_000, ScheduleStatus.PAID),
            item("income", 24, 168_200, ScheduleStatus.UPCOMING),
        )

        val summary = BillsCalendarEngine.summarizePayable(items)

        assertEquals(100_000, summary.totalCents)
        assertEquals(50_000, summary.pendingCents)
        assertEquals(50_000, summary.paidCents)
        assertEquals(3, summary.totalCount)
        assertEquals(2, summary.pendingCount)
        assertEquals(1, summary.paidCount)
        assertEquals(50, summary.progressPercent)
    }

    @Test fun groupPayableSeparatesOverdueThisWeekLaterAndPaid() {
        // today is 2026-09-10
        val items = listOf(
            item("late", 8, -10_000, ScheduleStatus.MISSED),
            item("week", 15, -25_000, ScheduleStatus.UPCOMING),
            item("later", 28, -40_000, ScheduleStatus.UPCOMING),
            item("paid", 5, -15_000, ScheduleStatus.PAID),
            item("income", 12, 100_000, ScheduleStatus.UPCOMING),
        )

        val allSections = BillsCalendarEngine.groupPayable(items, PayableFilter.ALL, today)
        assertEquals(
            listOf(PayableGroupKind.OVERDUE, PayableGroupKind.THIS_WEEK, PayableGroupKind.LATER, PayableGroupKind.PAID),
            allSections.map(PayableSection::kind),
        )
        assertEquals(listOf(10_000L, 25_000L, 40_000L, 15_000L), allSections.map(PayableSection::totalCents))

        val pendingSections = BillsCalendarEngine.groupPayable(items, PayableFilter.PENDING, today)
        assertEquals(
            listOf(PayableGroupKind.OVERDUE, PayableGroupKind.THIS_WEEK, PayableGroupKind.LATER),
            pendingSections.map(PayableSection::kind),
        )

        val paidSections = BillsCalendarEngine.groupPayable(items, PayableFilter.PAID, today)
        assertEquals(listOf(PayableGroupKind.PAID), paidSections.map(PayableSection::kind))
        assertEquals(listOf("paid"), paidSections.single().items.map(BillCalendarItem::id))
    }

    @Test fun mergePayableItemsIncludesCardBillsAndAvoidsDuplicateCardSchedule() {
        val scheduled = listOf(
            item("agua", 11, -25_000, ScheduleStatus.UPCOMING).copy(accountName = "Mercado Pago"),
            item("nubank_placeholder", 13, -1_000, ScheduleStatus.UPCOMING).copy(accountName = "Nubank (Crédito)"),
        )
        val cards = listOf(
            item("cc_nubank", 13, -53_131, ScheduleStatus.UPCOMING).copy(accountName = "Nubank (Crédito)", isCreditCard = true),
            item("cc_picpay", 15, 0, ScheduleStatus.PAID).copy(accountName = "Picpay (Crédito)", isCreditCard = true),
        )

        val merged = BillsCalendarEngine.mergePayableItems(scheduled, cards)
        assertEquals(listOf("agua", "cc_nubank"), merged.map(BillCalendarItem::id))

        val summary = BillsCalendarEngine.summarizePayable(merged)
        assertEquals(78_131, summary.totalCents)
        assertEquals(2, summary.totalCount)
    }

    @Test fun creditCardBillsUsePerCycleAmountsInsteadOfRepeatingTotalBalance() {
        val dayOfMonthCycle = CreditCardCycle(statementDay = 6, paymentDue = CreditCardCycle.PaymentDue.DayOfMonth(13))
        val febCycle = dayOfMonthCycle.statementCycleForDueDate(DayDate(2027, 2, 13))!!
        assertEquals(DayDate(2027, 1, 7), febCycle.start)
        assertEquals(DayDate(2027, 2, 6), febCycle.end)

        val offsetCycle = CreditCardCycle(statementDay = 15, paymentDue = CreditCardCycle.PaymentDue.DaysAfter(25))
        val aprCycle = offsetCycle.statementCycleForDueDate(DayDate(2026, 4, 9))!!
        assertEquals(DayDate(2026, 2, 16), aprCycle.start)
        assertEquals(DayDate(2026, 3, 15), aprCycle.end)

        val dues = listOf(
            CreditCardCycle.StatementDue(38_575L, 0L, 38_575L, DayDate(2027, 2, 13)),
            CreditCardCycle.StatementDue(14_556L, 0L, 14_556L, DayDate(2027, 3, 13)),
            CreditCardCycle.StatementDue(0L, 0L, 0L, DayDate(2027, 4, 13)),
        )
        val card = CreditCardStatus(
            "nu", "Nubank (Crédito)", -53_131L,
            CreditCardConfig(statementDay = 6, dueDay = 13),
            0L, null, false, dues,
        )
        val feb = BillsCalendarEngine.itemsForCreditCards(listOf(card), 2027, 2, DayDate(2026, 12, 29)).single()
        val mar = BillsCalendarEngine.itemsForCreditCards(listOf(card), 2027, 3, DayDate(2026, 12, 29)).single()
        val apr = BillsCalendarEngine.itemsForCreditCards(listOf(card), 2027, 4, DayDate(2026, 12, 29)).single()
        assertEquals(-38_575L, feb.amountCents)
        assertEquals(-14_556L, mar.amountCents)
        assertEquals(0L, apr.amountCents)
    }

    @Test fun aWeekendSkippingBillIsDrawnOnTheDayTheWeekendDaysGive() {
        // The 25th skips weekends "before"; Apr 25 2026 is a Saturday, so Actual stores Friday the 24th.
        val salary = schedule(
            nextDate = DayDate(2026, 4, 24),
            condition = ScheduleDateCondition.Recurring(
                RecurConfig(RecurConfig.Frequency.MONTHLY, 1, DayDate(2026, 1, 25), skipWeekend = true, weekendSolveMode = "before"),
            ),
            status = ScheduleStatus.UPCOMING,
        )
        fun days(weekend: Set<java.time.DayOfWeek>) = BillsCalendarEngine.itemsForSchedules(
            listOf(salary), emptyMap(), emptyMap(), 2026, 4, DayDate(2026, 4, 20), com.azimulkabir.actua.data.home.NonWorkingDays(weekend),
        ).map { it.date.day }

        assertEquals(listOf(24), days(com.azimulkabir.actua.data.home.MonthStartRule.DEFAULT_WEEKEND_DAYS))
        assertEquals(listOf(23), days(setOf(java.time.DayOfWeek.FRIDAY, java.time.DayOfWeek.SATURDAY)))
    }

    private fun schedule(
        nextDate: DayDate,
        condition: ScheduleDateCondition,
        status: ScheduleStatus,
        postsTransaction: Boolean = false,
    ) = ScheduleListItem(
        ActualScheduleSummary(
            "schedule", "Rent", null, nextDate, null, null, "account", null,
            ScheduledAmount.Fixed(-125_000), ScheduleAmountOp.APPROXIMATE, "isapprox", condition,
            postsTransaction, false, null, null, false, null, null, "category",
        ),
        status,
        "Checking",
        null,
    )

    private fun item(id: String, day: Int, amount: Long, status: ScheduleStatus) = BillCalendarItem(
        id,
        DayDate(2026, 9, day),
        id,
        amount,
        null,
        null,
        status,
    )

    private fun cardBill(
        dues: List<CreditCardCycle.StatementDue>?, today: DayDate, balance: Long = -5_000,
    ): BillCalendarItem {
        val card = CreditCardStatus("card1", "Visa", balance, CreditCardConfig(statementDay = 15, dueOffsetDays = 25),
            0, null, false, dues)
        return BillsCalendarEngine.itemsForCreditCards(listOf(card), 2026, 4, today).single()
    }

    private fun statement(remaining: Long, balance: Long = 25_000L) =
        CreditCardCycle.StatementDue(balance, balance - remaining, remaining, DayDate(2026, 4, 9))

    @Test fun creditCardBillUsesTheStatementDueInsteadOfTheLiveBalance() {
        val paid = cardBill(listOf(statement(remaining = 0)), DayDate(2026, 4, 5))
        assertEquals(DayDate(2026, 4, 9), paid.date)
        assertEquals(ScheduleStatus.PAID, paid.status)
        assertEquals(-25_000L, paid.amountCents)

        val zero = cardBill(listOf(statement(remaining = 0, balance = 0)), DayDate(2026, 4, 5))
        assertEquals(ScheduleStatus.PAID, zero.status)
        assertEquals(0L, zero.amountCents)

        val upcoming = cardBill(listOf(statement(remaining = 10_000)), DayDate(2026, 4, 5))
        assertEquals(ScheduleStatus.UPCOMING, upcoming.status)
        assertEquals(-10_000L, upcoming.amountCents)

        assertEquals(ScheduleStatus.MISSED, cardBill(listOf(statement(remaining = 25_000)), DayDate(2026, 4, 10)).status)
    }

    @Test fun partlyPaidCardBillIsNotOverdueAfterItsDueDate() {
        val today = DayDate(2026, 4, 10)
        val bill = cardBill(listOf(statement(remaining = 10_000)), today)
        assertEquals(ScheduleStatus.DUE, bill.status)
        assertTrue(bill.isPartlyPaid)
        assertEquals(-10_000L, bill.amountCents)

        val summary = BillsCalendarEngine.summarize(listOf(bill))
        assertEquals(0L, summary.overdueCents)
        assertEquals(10_000L, summary.upcomingCents)
        assertTrue(BillsCalendarEngine.filter(listOf(bill), BillFilter.OVERDUE, null).isEmpty())
        assertEquals(listOf(bill), BillsCalendarEngine.filter(listOf(bill), BillFilter.UPCOMING, null))

        val next = requireNotNull(nextPayment(listOf(statement(remaining = 10_000)), today))
        assertEquals(ScheduleStatus.DUE, next.status)
        assertTrue(next.isPartlyPaid)
    }

    @Test fun creditCardBillFallsBackToTheLiveBalanceWithoutStatementData() {
        val bill = cardBill(null, DayDate(2026, 4, 5))
        assertEquals(ScheduleStatus.UPCOMING, bill.status)
        assertEquals(-5_000L, bill.amountCents)
        assertEquals(ScheduleStatus.PAID, cardBill(null, DayDate(2026, 4, 5), balance = 0).status)
    }

    private fun nextPayment(
        dues: List<CreditCardCycle.StatementDue>?, today: DayDate, balance: Long = -5_000, closed: Boolean = false,
    ) = BillsCalendarEngine.nextCreditCardPayments(
        listOf(CreditCardStatus("card1", "Visa", balance, CreditCardConfig(statementDay = 15, dueOffsetDays = 25),
            0, null, closed, dues)),
        today,
    ).singleOrNull()

    @Test fun nextCreditCardPaymentIsTheUnpaidStatementUntilItIsPaid() {
        val upcoming = requireNotNull(nextPayment(listOf(statement(remaining = 10_000)), DayDate(2026, 4, 5)))
        assertEquals(DayDate(2026, 4, 9), upcoming.date)
        assertEquals(-10_000L, upcoming.amountCents)
        assertEquals(ScheduleStatus.UPCOMING, upcoming.status)
        assertEquals(ScheduleStatus.DUE, nextPayment(listOf(statement(remaining = 10_000)), DayDate(2026, 4, 9))?.status)

        val overdue = requireNotNull(nextPayment(listOf(statement(remaining = 25_000)), DayDate(2026, 4, 12)))
        assertEquals(DayDate(2026, 4, 9), overdue.date)
        assertEquals(ScheduleStatus.MISSED, overdue.status)

        assertEquals(null, nextPayment(listOf(statement(remaining = 0)), DayDate(2026, 4, 5)))
    }

    @Test fun nextCreditCardPaymentIsTheLiveBalanceOnceTheLastDueDateHasPassed() {
        val next = requireNotNull(nextPayment(listOf(statement(remaining = 0)), DayDate(2026, 4, 12)))
        assertEquals(DayDate(2026, 5, 10), next.date)
        assertEquals(-5_000L, next.amountCents)

        assertEquals(DayDate(2026, 4, 9), nextPayment(null, DayDate(2026, 4, 5))?.date)
        assertEquals(null, nextPayment(null, DayDate(2026, 4, 5), balance = 0))
        assertEquals(null, nextPayment(null, DayDate(2026, 4, 5), closed = true))
    }
}
