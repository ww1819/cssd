package com.cssd.flow;

import com.cssd.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CostReportController {
    private final CostReportService costReportService;

    public CostReportController(CostReportService costReportService) {
        this.costReportService = costReportService;
    }

    @GetMapping("/cost/report")
    public ApiResult<?> report(@RequestParam(required = false) String from,
                               @RequestParam(required = false) String to,
                               @RequestParam(required = false) String deptId,
                               @RequestParam(required = false) String packType) {
        return ApiResult.ok(costReportService.report(from, to, deptId, packType));
    }
}
