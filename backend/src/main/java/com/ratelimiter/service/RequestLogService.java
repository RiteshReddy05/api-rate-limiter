package com.ratelimiter.service;

import com.ratelimiter.entity.RequestLog;
import com.ratelimiter.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RequestLogService {

    private final RequestLogRepository requestLogRepository;

    @Async
    public void logRequest(RequestLog logEntry) {
        try {
            requestLogRepository.save(logEntry);
        } catch (Exception e) {
            log.error("Failed to save request log", e);
        }
    }
}
