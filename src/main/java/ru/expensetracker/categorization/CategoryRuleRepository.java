package ru.expensetracker.categorization;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRuleRepository extends JpaRepository<CategoryRule, Long> {

    List<CategoryRule> findByUserIdOrderByPriorityDescIdAsc(Long userId);

    List<CategoryRule> findByUserIdIsNullOrderByPriorityDescIdAsc();

    Optional<CategoryRule> findByIdAndUserId(Long id, Long userId);
}
