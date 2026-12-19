package ru.expensetracker.recurring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringPaymentRepository extends JpaRepository<RecurringPayment, Long> {

    List<RecurringPayment> findByUserIdOrderByNextDateAsc(Long userId);

    Optional<RecurringPayment> findByIdAndUserId(Long id, Long userId);

    List<RecurringPayment> findByActiveTrueAndNextDateLessThanEqual(LocalDate date);
}
