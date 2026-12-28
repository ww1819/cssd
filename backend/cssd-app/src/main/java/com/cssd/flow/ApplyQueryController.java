package com.cssd.flow;

import com.cssd.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApplyQueryController {
    private final ApplyQueryService applyQueryService;

    public ApplyQueryController(ApplyQueryService applyQueryService) {
        this.applyQueryService = applyQueryService;
    }

    @GetMapping("/apply-query")
    public ApiResult<?> query() {
        return ApiResult.ok(applyQueryService.query());
    }
}
