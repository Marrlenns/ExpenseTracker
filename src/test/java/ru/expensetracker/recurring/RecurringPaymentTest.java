package ru.expensetracker.recurring;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RecurringPaymentTest {

    private RecurringPayment payment(Frequency f, LocalDate start) {
        RecurringPayment p = new RecurringPayment();
        p.setFrequency(f);
        p.setStartDate(start);
        p.setDayOfMonth(start.getDayOfMonth());
        p.setNextDate(start);
        return p;
    }

    @Test
    void monthlyKeepsDayOfMonthAfterShortMonths() {
        RecurringPayment p = payment(Frequency.MONTHLY, LocalDate.of(2025, 1, 31));
        LocalDate feb = p.dateAfter(LocalDate.of(2025, 1, 31));
        assertThat(feb).isEqualTo(LocalDate.of(2025, 2, 28));
        assertThat(p.dateAfter(feb)).isEqualTo(LocalDate.of(2025, 3, 31));
    }

    @Test
    void weeklyAndYearly() {
        assertThat(payment(Frequency.WEEKLY, LocalDate.of(2025, 3, 1)).dateAfter(LocalDate.of(2025, 3, 1)))
                .isEqualTo(LocalDate.of(2025, 3, 8));
        assertThat(payment(Frequency.YEARLY, LocalDate.of(2024, 2, 29)).dateAfter(LocalDate.of(2024, 2, 29)))
                .isEqualTo(LocalDate.of(2025, 2, 28));
    }

    @Test
    void finishedAfterEndDate() {
        RecurringPayment p = payment(Frequency.MONTHLY, LocalDate.of(2025, 1, 10));
        p.setEndDate(LocalDate.of(2025, 2, 1));
        assertThat(p.isFinished()).isFalse();
        p.setNextDate(LocalDate.of(2025, 2, 10));
        assertThat(p.isFinished()).isTrue();
    }
}
