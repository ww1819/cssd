package com.cssd.flow;

import com.cssd.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ReportStatController {
    private final ReportStatService reportStatService;

    public ReportStatController(ReportStatService reportStatService) {
        this.reportStatService = reportStatService;
    }

    @GetMapping("/report/staff-workload")
    public ApiResult<?> staffWorkload(@RequestParam(required = false) String from,
                                      @RequestParam(required = false) String to,
                                      @RequestParam(required = false) String staffName) {
        return ApiResult.ok(reportStatService.staffWorkload(from, to, staffName));
    }

    @GetMapping("/report/dept-consume")
    public ApiResult<?> deptConsume(@RequestParam(required = false) String from,
                                    @RequestParam(required = false) String to,
                                    @RequestParam(required = false) String deptId) {
        return ApiResult.ok(reportStatService.deptConsume(from, to, deptId));
    }

    @GetMapping("/report/ster-load")
    public ApiResult<?> sterLoad(@RequestParam(required = false) String from,
                                 @RequestParam(required = false) String to,
                                 @RequestParam(required = false) String deviceNo) {
        return ApiResult.ok(reportStatService.sterLoad(from, to, deviceNo));
    }

    @GetMapping("/report/dept-charge-summary")
    public ApiResult<?> deptChargeSummary(@RequestParam(required = false) String from,
                                          @RequestParam(required = false) String to,
                                          @RequestParam(required = false) String deptId) {
        return ApiResult.ok(reportStatService.deptChargeSummary(from, to, deptId));
    }

    @GetMapping("/report/cost-compose")
    public ApiResult<?> costCompose(@RequestParam(required = false) String from,
                                    @RequestParam(required = false) String to) {
        return ApiResult.ok(reportStatService.costCompose(from, to));
    }

    @GetMapping("/report/cost-diff")
    public ApiResult<?> costDiff(@RequestParam(required = false) String from,
                                 @RequestParam(required = false) String to,
                                 @RequestParam(required = false) String deptId) {
        return ApiResult.ok(reportStatService.costDiff(from, to, deptId));
    }

    @GetMapping("/report/reuse-flow")
    public ApiResult<?> reuseFlow(@RequestParam(required = false) String from,
                                  @RequestParam(required = false) String to) {
        return ApiResult.ok(reportStatService.reuseFlow(from, to));
    }

    @GetMapping("/report/sterile-stock-warn")
    public ApiResult<?> sterileStockWarn(@RequestParam(required = false) String statDate,
                                         @RequestParam(required = false) String templateName) {
        return ApiResult.ok(reportStatService.sterileStockWarn(statDate, templateName));
    }

    @GetMapping("/report/external-summary")
    public ApiResult<?> externalSummary(@RequestParam(required = false) String from,
                                        @RequestParam(required = false) String to,
                                        @RequestParam(required = false) String vendorName) {
        return ApiResult.ok(reportStatService.externalSummary(from, to, vendorName));
    }
}
