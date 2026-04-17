package com.ratelimiter.repository;

import com.ratelimiter.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import java.util.List;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {
    Optional<ApiKey> findByKeyValue(String keyValue);
    List<ApiKey> findByStatus(ApiKey.Status status);
    boolean existsByKeyValue(String keyValue);

    @Query("SELECT COUNT(a) FROM ApiKey a WHERE a.status = 'ACTIVE'")
    long countActiveKeys();
}
