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
public class PackCostController {
    private final PackCostService packCostService;

    public PackCostController(PackCostService packCostService) {
        this.packCostService = packCostService;
    }

    @GetMapping("/cost/pack/templates")
    public ApiResult<?> templates() {
        return ApiResult.ok(packCostService.templates());
    }

    @GetMapping("/cost/pack/preview")
    public ApiResult<?> preview(@RequestParam String templateId,
                                @RequestParam(required = false) String versionNo,
                                @RequestParam(required = false) String effectiveDate) {
        return ApiResult.ok(packCostService.preview(templateId, versionNo, effectiveDate));
    }

    @GetMapping("/cost/pack/latest")
    public ApiResult<?> latest(@RequestParam String templateId) {
        return ApiResult.ok(packCostService.latest(templateId));
    }

    @PostMapping("/cost/pack/generate")
    public ApiResult<?> generate(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(packCostService.generate(body));
    }
}
