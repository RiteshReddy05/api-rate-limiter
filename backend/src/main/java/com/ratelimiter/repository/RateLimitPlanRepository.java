package com.ratelimiter.repository;

import com.ratelimiter.entity.RateLimitPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface RateLimitPlanRepository extends JpaRepository<RateLimitPlan, Long> {
    Optional<RateLimitPlan> findByName(String name);
    List<RateLimitPlan> findByIsActiveTrue();
}
