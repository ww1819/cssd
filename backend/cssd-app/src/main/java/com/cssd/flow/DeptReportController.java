package com.cssd.flow;

import com.cssd.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DeptReportController {
    private final DeptReportService deptReportService;

    public DeptReportController(DeptReportService deptReportService) {
        this.deptReportService = deptReportService;
    }

    @GetMapping("/dept-stock-flow")
    public ApiResult<?> stockFlow() {
        return ApiResult.ok(deptReportService.stockFlow());
    }

    @GetMapping("/dept-month-balance")
    public ApiResult<?> monthBalance(@RequestParam(required = false) String month,
                                     @RequestParam(required = false) String deptId) {
        return ApiResult.ok(deptReportService.monthBalance(month, deptId));
    }

    @GetMapping("/dept-use-stat")
    public ApiResult<?> useStat(@RequestParam(required = false) String month,
                                @RequestParam(required = false) String deptId) {
        return ApiResult.ok(deptReportService.useStat(month, deptId));
    }

    @GetMapping("/dept-implant-reg")
    public ApiResult<?> implantReg() {
        return ApiResult.ok(deptReportService.implantReg());
    }
}
