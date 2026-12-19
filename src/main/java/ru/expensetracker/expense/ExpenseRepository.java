package ru.expensetracker.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    List<Expense> findByUserIdAndReceiptIdOrderByIdAsc(Long userId, Long receiptId);

    List<Expense> findByUserIdAndExpenseDateBetweenOrderByExpenseDateDesc(Long userId, LocalDate from, LocalDate to);

    List<Expense> findTop10ByUserIdOrderByExpenseDateDescIdDesc(Long userId);

    /** Последние расходы пользователя — обучающая выборка для классификатора. */
    List<Expense> findTop2000ByUserIdOrderByIdDesc(Long userId);

    @Modifying
    @Query("update Expense e set e.category.id = :to where e.category.id = :from")
    void reassignCategory(@Param("from") Long fromCategoryId, @Param("to") Long toCategoryId);
}
