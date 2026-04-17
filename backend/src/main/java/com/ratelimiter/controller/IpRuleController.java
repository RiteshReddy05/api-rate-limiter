package com.ratelimiter.controller;

import com.ratelimiter.dto.ApiResponse;
import com.ratelimiter.dto.IpRuleDto;
import com.ratelimiter.service.IpRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ip-rules")
@RequiredArgsConstructor
public class IpRuleController {

    private final IpRuleService ipRuleService;

    @PostMapping
    public ResponseEntity<ApiResponse<IpRuleDto.Response>> createRule(@Valid @RequestBody IpRuleDto.CreateRequest request) {
        IpRuleDto.Response response = ipRuleService.createRule(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("IP rule created", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IpRuleDto.Response>>> getAllRules() {
        return ResponseEntity.ok(ApiResponse.ok(ipRuleService.getAllRules()));
    }

    @GetMapping("/type/{ruleType}")
    public ResponseEntity<ApiResponse<List<IpRuleDto.Response>>> getRulesByType(@PathVariable String ruleType) {
        return ResponseEntity.ok(ApiResponse.ok(ipRuleService.getRulesByType(ruleType)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRule(@PathVariable Long id) {
        ipRuleService.deleteRule(id);
        return ResponseEntity.ok(ApiResponse.ok("IP rule deleted", null));
    }
}
