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

import java.util.Map;

@RestController
@RequestMapping("/api")
public class RecallController {
    private final RecallService recallService;

    public RecallController(RecallService recallService) {
        this.recallService = recallService;
    }

    @GetMapping("/recall")
    public ApiResult<?> list(PageQuery q,
                             @RequestParam(required = false) String recallType,
                             @RequestParam(required = false) String riskLevel) {
        return ApiResult.ok(recallService.list(q, recallType, riskLevel));
    }

    @GetMapping("/recall/lookup")
    public ApiResult<?> lookup(@RequestParam String keyword,
                               @RequestParam(required = false) String scope) {
        return ApiResult.ok(recallService.lookup(keyword, scope));
    }

    @GetMapping("/recall/{id}")
    public ApiResult<?> detail(@PathVariable String id) {
        return ApiResult.ok(recallService.detail(id));
    }

    @GetMapping("/recall/{id}/items")
    public ApiResult<?> items(@PathVariable String id) {
        return ApiResult.ok(recallService.items(id));
    }

    @GetMapping("/recall/{id}/logs")
    public ApiResult<?> logs(@PathVariable String id) {
        return ApiResult.ok(recallService.logs(id));
    }

    @PostMapping("/recall")
    public ApiResult<?> create(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(recallService.create(body));
    }

    @PostMapping("/recall/{id}")
    public ApiResult<?> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(recallService.update(id, body));
    }

    @PostMapping("/recall/{id}/submit")
    public ApiResult<?> submit(@PathVariable String id) {
        return ApiResult.ok(recallService.submit(id));
    }

    @PostMapping("/recall/{id}/close")
    public ApiResult<?> close(@PathVariable String id) {
        return ApiResult.ok(recallService.close(id));
    }

    @PostMapping("/recall/return")
    public ApiResult<?> recallReturn(@RequestBody Map<String, String> body) {
        return ApiResult.ok(recallService.confirmReturn(
                body == null ? null : body.get("barcode"),
                body == null ? null : body.get("recallId")));
    }
}
