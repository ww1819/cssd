package com.cssd.flow;

import com.cssd.common.ApiResult;
import com.cssd.common.PageQuery;
import org.springframework.web.bind.annotation.DeleteMapping;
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
public class AdverseEventController {
    private final AdverseEventService adverseEventService;

    public AdverseEventController(AdverseEventService adverseEventService) {
        this.adverseEventService = adverseEventService;
    }

    @GetMapping("/adverse-event")
    public ApiResult<?> list(PageQuery q) {
        return ApiResult.ok(adverseEventService.list(q));
    }

    @GetMapping("/adverse-event/lookup")
    public ApiResult<?> lookup(@RequestParam String barcode) {
        return ApiResult.ok(adverseEventService.lookupPack(barcode));
    }

    @GetMapping("/adverse-event/{id}/items")
    public ApiResult<?> items(@PathVariable String id) {
        return ApiResult.ok(adverseEventService.items(id));
    }

    @PostMapping("/adverse-event")
    public ApiResult<?> save(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(adverseEventService.save(body));
    }

    @PostMapping("/adverse-event/{id}")
    public ApiResult<?> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        return ApiResult.ok(adverseEventService.save(body));
    }

    @PostMapping("/adverse-event/{id}/submit")
    public ApiResult<?> submit(@PathVariable String id) {
        return ApiResult.ok(adverseEventService.submit(id));
    }

    @PostMapping("/adverse-event/{id}/approve")
    public ApiResult<?> approve(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResult.ok(adverseEventService.approve(id, body));
    }

    @PostMapping("/adverse-event/{id}/void")
    public ApiResult<?> voidBill(@PathVariable String id) {
        return ApiResult.ok(adverseEventService.voidBill(id));
    }

    @DeleteMapping("/adverse-event/{id}")
    public ApiResult<?> delete(@PathVariable String id) {
        adverseEventService.delete(id);
        return ApiResult.ok();
    }

    @PostMapping("/adverse-event/{id}/delete")
    public ApiResult<?> deletePost(@PathVariable String id) {
        adverseEventService.delete(id);
        return ApiResult.ok();
    }
}
