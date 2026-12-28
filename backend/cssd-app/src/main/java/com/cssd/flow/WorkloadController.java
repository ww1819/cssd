package com.cssd.flow;

import com.cssd.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class WorkloadController {
    private final WorkloadService workloadService;

    public WorkloadController(WorkloadService workloadService) {
        this.workloadService = workloadService;
    }

    @GetMapping("/cost/workload")
    public ApiResult<?> report(@RequestParam(required = false) String from,
                               @RequestParam(required = false) String to,
                               @RequestParam(required = false) String dim) {
        return ApiResult.ok(workloadService.report(from, to, dim));
    }

    @PostMapping("/cost/workload/generate")
    public ApiResult<?> generate(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(workloadService.generate(body));
    }
}
