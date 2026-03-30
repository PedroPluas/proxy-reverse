package com.example.app.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class TestController {

    @GetMapping("/hello")
    public Map<String, Object> hello() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Hello from backend");
        response.put("service", "proxyapp");
        return response;
    }

    @GetMapping("/headers")
    public Map<String, Object> headers(HttpServletRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("host", request.getHeader("Host"));
        response.put("xRealIp", request.getHeader("X-Real-IP"));
        response.put("xForwardedFor", request.getHeader("X-Forwarded-For"));
        response.put("xForwardedProto", request.getHeader("X-Forwarded-Proto"));
        response.put("remoteAddr", request.getRemoteAddr());
        return response;
    }
}