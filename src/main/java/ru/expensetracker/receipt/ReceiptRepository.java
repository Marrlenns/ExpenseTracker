package ru.expensetracker.receipt;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    Page<Receipt> findByUserIdOrderByUploadedAtDesc(Long userId, Pageable pageable);

    Optional<Receipt> findByIdAndUserId(Long id, Long userId);
}
