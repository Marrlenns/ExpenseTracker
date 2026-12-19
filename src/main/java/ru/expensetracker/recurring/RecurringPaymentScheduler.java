package ru.expensetracker.recurring;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Каждый день в 00:05 (и при запуске приложения) создаёт расходы по наступившим регулярным платежам.
 */
@Component
public class RecurringPaymentScheduler {

    private final RecurringPaymentService service;

    public RecurringPaymentScheduler(RecurringPaymentService service) {
        this.service = service;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        service.processDue(LocalDate.now());
    }

    @Scheduled(cron = "${app.recurring.cron:0 5 0 * * *}")
    public void daily() {
        service.processDue(LocalDate.now());
    }
}
