package ru.expensetracker.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** Системные категории + категории пользователя. */
    @Query("select c from Category c where c.userId is null or c.userId = :userId order by c.userId nulls first, c.id")
    List<Category> findAvailable(@Param("userId") Long userId);

    Optional<Category> findByCodeAndUserIdIsNull(String code);
}
