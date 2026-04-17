package com.ratelimiter.controller;

import com.ratelimiter.service.GatewayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gateway")
@RequiredArgsConstructor
public class GatewayController {

    private final GatewayService gatewayService;

    @RequestMapping(value = "/**", method = {
            RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT,
            RequestMethod.DELETE, RequestMethod.PATCH
    })
    public ResponseEntity<String> proxy(HttpServletRequest request,
                                         @RequestBody(required = false) String body) {
        String fullPath = request.getRequestURI();
        String path = fullPath.startsWith("/gateway/") ? fullPath.substring("/gateway/".length()) : "";
        return gatewayService.processRequest(request, path, body);
    }
}
