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
public class ReturnApplyController {
    private final ReturnApplyService returnApplyService;

    public ReturnApplyController(ReturnApplyService returnApplyService) {
        this.returnApplyService = returnApplyService;
    }

    @GetMapping("/return-apply")
    public ApiResult<?> list(PageQuery q) {
        return ApiResult.ok(returnApplyService.list(q));
    }

    @GetMapping("/return-approve")
    public ApiResult<?> approveList(PageQuery q) {
        return ApiResult.ok(returnApplyService.listApprove(q));
    }

    @PostMapping("/return-approve/{id}/approve")
    public ApiResult<?> approve(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResult.ok(returnApplyService.approve(id, body));
    }

    @GetMapping("/return-apply/stock")
    public ApiResult<?> stock(@RequestParam(required = false) String deptId) {
        return ApiResult.ok(returnApplyService.deptStock(deptId));
    }

    @GetMapping("/return-apply/{id}/items")
    public ApiResult<?> items(@PathVariable String id) {
        return ApiResult.ok(returnApplyService.items(id));
    }

    @PostMapping("/return-apply")
    public ApiResult<?> save(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(returnApplyService.save(body));
    }

    @PostMapping("/return-apply/{id}")
    public ApiResult<?> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        return ApiResult.ok(returnApplyService.save(body));
    }

    @PostMapping("/return-apply/{id}/submit")
    public ApiResult<?> submit(@PathVariable String id) {
        return ApiResult.ok(returnApplyService.submit(id));
    }

    @PostMapping("/return-apply/{id}/void")
    public ApiResult<?> voidBill(@PathVariable String id) {
        return ApiResult.ok(returnApplyService.voidBill(id));
    }

    @DeleteMapping("/return-apply/{id}")
    public ApiResult<?> delete(@PathVariable String id) {
        returnApplyService.delete(id);
        return ApiResult.ok();
    }

    @PostMapping("/return-apply/{id}/delete")
    public ApiResult<?> deletePost(@PathVariable String id) {
        returnApplyService.delete(id);
        return ApiResult.ok();
    }
}
