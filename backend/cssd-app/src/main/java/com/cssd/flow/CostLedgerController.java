package com.cssd.flow;

import com.cssd.common.ApiResult;
import com.cssd.common.PageQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CostLedgerController {
    private final CostLedgerService costLedgerService;

    public CostLedgerController(CostLedgerService costLedgerService) {
        this.costLedgerService = costLedgerService;
    }

    @GetMapping("/cost/ledger")
    public ApiResult<?> list(PageQuery q,
                             @RequestParam(required = false) String billNo,
                             @RequestParam(required = false) String packName,
                             @RequestParam(required = false) String versionNo) {
        return ApiResult.ok(costLedgerService.list(q, billNo, packName, versionNo));
    }

    @GetMapping("/cost/ledger/export")
    public ApiResult<?> export(PageQuery q,
                               @RequestParam(required = false) String billNo,
                               @RequestParam(required = false) String packName,
                               @RequestParam(required = false) String versionNo) {
        return ApiResult.ok(costLedgerService.exportRows(q, billNo, packName, versionNo));
    }

    @GetMapping("/cost/ledger/{id}")
    public ApiResult<?> detail(@PathVariable String id) {
        return ApiResult.ok(costLedgerService.detail(id));
    }
}
