package com.ratelimiter.repository;

import com.ratelimiter.entity.RequestLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface RequestLogRepository extends JpaRepository<RequestLog, Long> {

    Page<RequestLog> findByTimestampBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);

    Page<RequestLog> findByApiKeyValueAndTimestampBetween(String apiKeyValue, LocalDateTime start, LocalDateTime end, Pageable pageable);

    Page<RequestLog> findByIpAddressAndTimestampBetween(String ipAddress, LocalDateTime start, LocalDateTime end, Pageable pageable);

    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.timestamp >= :since")
    long countRequestsSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.statusCode >= 400 AND r.timestamp >= :since")
    long countErrorsSince(@Param("since") LocalDateTime since);

    @Query("SELECT AVG(r.responseTimeMs) FROM RequestLog r WHERE r.timestamp >= :since")
    Double avgResponseTimeSince(@Param("since") LocalDateTime since);

    @Query("SELECT r.apiKeyValue, COUNT(r) as cnt FROM RequestLog r WHERE r.timestamp >= :since GROUP BY r.apiKeyValue ORDER BY cnt DESC")
    List<Object[]> findTopConsumersSince(@Param("since") LocalDateTime since, Pageable pageable);

    @Query("SELECT r.ipAddress, COUNT(r) as cnt FROM RequestLog r WHERE r.timestamp >= :since GROUP BY r.ipAddress ORDER BY cnt DESC")
    List<Object[]> findTopIpsSince(@Param("since") LocalDateTime since, Pageable pageable);

    @Query("SELECT r.statusCode, COUNT(r) FROM RequestLog r WHERE r.timestamp >= :since GROUP BY r.statusCode")
    List<Object[]> countByStatusCodeSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.ipAddress = :ip AND r.timestamp >= :since")
    long countByIpSince(@Param("ip") String ip, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.ipAddress = :ip AND r.blockedReason IS NOT NULL AND r.timestamp >= :since")
    long countBlockedByIpSince(@Param("ip") String ip, @Param("since") LocalDateTime since);
}
