package com.ratelimiter.controller;

import com.ratelimiter.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class HealthController {

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;

    @GetMapping("/api/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        boolean mysqlUp = checkMySQL();
        boolean redisUp = checkRedis();

        Map<String, Object> healthData = Map.of(
                "status", (mysqlUp && redisUp) ? "UP" : "DEGRADED",
                "mysql", mysqlUp ? "UP" : "DOWN",
                "redis", redisUp ? "UP" : "DOWN",
                "version", "1.0.0"
        );

        return ResponseEntity.ok(ApiResponse.ok(healthData));
    }

    private boolean checkMySQL() {
        try (Connection conn = dataSource.getConnection()) {
            return conn.isValid(3);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean checkRedis() {
        try {
            String pong = redisTemplate.getConnectionFactory().getConnection().ping();
            return "PONG".equals(pong);
        } catch (Exception e) {
            return false;
        }
    }
}
