package com.ratelimiter.service;

import com.ratelimiter.dto.IpRuleDto;
import com.ratelimiter.entity.IpRule;
import com.ratelimiter.exception.DuplicateResourceException;
import com.ratelimiter.exception.ResourceNotFoundException;
import com.ratelimiter.repository.IpRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class IpRuleService {

    private final IpRuleRepository ipRuleRepository;
    private final StringRedisTemplate redisTemplate;

    private static final String WHITELIST_CACHE_KEY = "ip:whitelist:";
    private static final String BLACKLIST_CACHE_KEY = "ip:blacklist:";

    @Transactional
    public IpRuleDto.Response createRule(IpRuleDto.CreateRequest request) {
        IpRule.RuleType ruleType = IpRule.RuleType.valueOf(request.getRuleType().toUpperCase());

        if (ipRuleRepository.existsByIpAddressAndRuleType(request.getIpAddress(), ruleType)) {
            throw new DuplicateResourceException("Rule already exists for IP: " + request.getIpAddress());
        }

        IpRule rule = IpRule.builder()
                .ipAddress(request.getIpAddress())
                .ruleType(ruleType)
                .reason(request.getReason())
                .autoBlocked(false)
                .expiresAt(request.getExpiresAt())
                .build();

        rule = ipRuleRepository.save(rule);
        cacheRule(rule);

        log.info("Created {} rule for IP: {}", ruleType, request.getIpAddress());
        return mapToResponse(rule);
    }

    public List<IpRuleDto.Response> getAllRules() {
        return ipRuleRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<IpRuleDto.Response> getRulesByType(String ruleType) {
        IpRule.RuleType type = IpRule.RuleType.valueOf(ruleType.toUpperCase());
        return ipRuleRepository.findByRuleType(type).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteRule(Long id) {
        IpRule rule = ipRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("IP rule not found"));

        // Clear from cache
        String cacheKey = rule.getRuleType() == IpRule.RuleType.WHITELIST ?
                WHITELIST_CACHE_KEY : BLACKLIST_CACHE_KEY;
        redisTemplate.delete(cacheKey + rule.getIpAddress());

        ipRuleRepository.delete(rule);
        log.info("Deleted IP rule: {} for IP: {}", rule.getRuleType(), rule.getIpAddress());
    }

    public boolean isWhitelisted(String ipAddress) {
        String cached = redisTemplate.opsForValue().get(WHITELIST_CACHE_KEY + ipAddress);
        if (cached != null) return true;

        boolean exists = ipRuleRepository.existsByIpAddressAndRuleType(ipAddress, IpRule.RuleType.WHITELIST);
        if (exists) {
            redisTemplate.opsForValue().set(WHITELIST_CACHE_KEY + ipAddress, "1", Duration.ofMinutes(5));
        }
        return exists;
    }

    public boolean isBlacklisted(String ipAddress) {
        String cached = redisTemplate.opsForValue().get(BLACKLIST_CACHE_KEY + ipAddress);
        if (cached != null) return true;

        boolean exists = ipRuleRepository.existsByIpAddressAndRuleType(ipAddress, IpRule.RuleType.BLACKLIST);
        if (exists) {
            redisTemplate.opsForValue().set(BLACKLIST_CACHE_KEY + ipAddress, "1", Duration.ofMinutes(5));
        }
        return exists;
    }

    @Transactional
    public void autoBlacklist(String ipAddress, String reason) {
        if (ipRuleRepository.existsByIpAddressAndRuleType(ipAddress, IpRule.RuleType.BLACKLIST)) {
            return;
        }

        IpRule rule = IpRule.builder()
                .ipAddress(ipAddress)
                .ruleType(IpRule.RuleType.BLACKLIST)
                .reason(reason)
                .autoBlocked(true)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();

        ipRuleRepository.save(rule);
        redisTemplate.opsForValue().set(BLACKLIST_CACHE_KEY + ipAddress, "1", Duration.ofHours(1));

        log.warn("AUTO-BLACKLISTED IP: {} for reason: {}", ipAddress, reason);
    }

    private void cacheRule(IpRule rule) {
        String key = rule.getRuleType() == IpRule.RuleType.WHITELIST ?
                WHITELIST_CACHE_KEY : BLACKLIST_CACHE_KEY;
        redisTemplate.opsForValue().set(key + rule.getIpAddress(), "1", Duration.ofMinutes(5));
    }

    private IpRuleDto.Response mapToResponse(IpRule rule) {
        return IpRuleDto.Response.builder()
                .id(rule.getId())
                .ipAddress(rule.getIpAddress())
                .ruleType(rule.getRuleType().name())
                .reason(rule.getReason())
                .autoBlocked(rule.getAutoBlocked())
                .expiresAt(rule.getExpiresAt())
                .createdAt(rule.getCreatedAt())
                .build();
    }
}
