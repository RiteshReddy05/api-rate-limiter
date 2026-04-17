package com.ratelimiter.repository;

import com.ratelimiter.entity.IpRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface IpRuleRepository extends JpaRepository<IpRule, Long> {
    Optional<IpRule> findByIpAddressAndRuleType(String ipAddress, IpRule.RuleType ruleType);
    List<IpRule> findByRuleType(IpRule.RuleType ruleType);
    boolean existsByIpAddressAndRuleType(String ipAddress, IpRule.RuleType ruleType);
    void deleteByIpAddressAndRuleType(String ipAddress, IpRule.RuleType ruleType);
}
