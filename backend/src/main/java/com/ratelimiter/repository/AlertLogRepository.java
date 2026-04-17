package com.ratelimiter.repository;

import com.ratelimiter.entity.AlertLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;

public interface AlertLogRepository extends JpaRepository<AlertLog, Long> {
    Page<AlertLog> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);
    Page<AlertLog> findByResolvedFalse(Pageable pageable);
    long countByResolvedFalse();
}
