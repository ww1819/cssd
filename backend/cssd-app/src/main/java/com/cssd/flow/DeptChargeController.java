package com.cssd.flow;

import com.cssd.common.ApiResult;
import com.cssd.common.PageQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DeptChargeController {
    private final DeptChargeService deptChargeService;

    public DeptChargeController(DeptChargeService deptChargeService) {
        this.deptChargeService = deptChargeService;
    }

    @GetMapping("/cost/charge")
    public ApiResult<?> list(PageQuery q,
                             @RequestParam(required = false) String packName,
                             @RequestParam(required = false) String externalFlag,
                             @RequestParam(required = false) String urgentFlag) {
        return ApiResult.ok(deptChargeService.list(q, packName, externalFlag, urgentFlag));
    }

    @GetMapping("/cost/charge/{id}")
    public ApiResult<?> detail(@PathVariable String id) {
        return ApiResult.ok(deptChargeService.detail(id));
    }

    @PostMapping("/cost/charge/settle")
    public ApiResult<?> settle(@RequestBody(required = false) Map<String, Object> body) {
        List<String> ids = new ArrayList<>();
        Object raw = body == null ? null : body.get("ids");
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    ids.add(String.valueOf(o));
                }
            }
        }
        return ApiResult.ok(deptChargeService.settle(ids));
    }
}
