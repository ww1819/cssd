package com.cssd.web;

import com.cssd.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public ApiResult<Map<String, String>> health() {
        return ApiResult.ok(Map.of(
                "status", "UP",
<<<<<<< HEAD
                "name", "医用消毒供应中心（CSSD）质量追溯管理系统",
                "version", "V 2.16",
                "frontendStack", "Vue 3 / Element Plus / Vite",
                "backendStack", "Spring Boot 3 / MyBatis-Plus / PostgreSQL"
=======
                "name", "消毒供应追溯系统软件",
                "version", "V1.0",
                "build", "一期",
                "backend", "V1.0"
>>>>>>> affa53542c9f0a3ddad9e3420ca0a89106c482e1
        ));
    }
}
