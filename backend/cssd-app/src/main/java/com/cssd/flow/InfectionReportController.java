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
public class InfectionReportController {
    private final InfectionReportService infectionReportService;

    public InfectionReportController(InfectionReportService infectionReportService) {
        this.infectionReportService = infectionReportService;
    }

    @GetMapping("/report/quality-monitor")
    public ApiResult<?> qualityMonitor(@RequestParam(required = false) String from,
                                       @RequestParam(required = false) String to) {
        return ApiResult.ok(infectionReportService.qualityMonitor(from, to));
    }

    @GetMapping("/report/adverse-summary")
    public ApiResult<?> adverseSummary(@RequestParam(required = false) String from,
                                       @RequestParam(required = false) String to,
                                       @RequestParam(required = false) String deptId,
                                       @RequestParam(required = false) String eventType,
                                       @RequestParam(required = false) String closedStatus) {
        return ApiResult.ok(infectionReportService.adverseSummary(from, to, deptId, eventType, closedStatus));
    }

    @GetMapping("/report/implant-trace")
    public ApiResult<?> implantTrace(@RequestParam(required = false) String from,
                                     @RequestParam(required = false) String to,
                                     @RequestParam(required = false) String deptId,
                                     @RequestParam(required = false) String keyword) {
        return ApiResult.ok(infectionReportService.implantTrace(from, to, deptId, keyword));
    }

    @GetMapping("/report/sterile-sample")
    public ApiResult<?> sterileSample(@RequestParam(required = false) String from,
                                      @RequestParam(required = false) String to,
                                      @RequestParam(required = false) String sampleResult) {
        return ApiResult.ok(infectionReportService.sterileSample(from, to, sampleResult));
    }

    @PostMapping("/report/sterile-sample")
    public ApiResult<?> saveSterileSample(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(infectionReportService.saveSterileSample(body));
    }
}
