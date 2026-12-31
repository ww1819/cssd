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
public class PackReturnController {
    private final PackReturnService packReturnService;

    public PackReturnController(PackReturnService packReturnService) {
        this.packReturnService = packReturnService;
    }

    @GetMapping("/pack-return")
    public ApiResult<?> list(PageQuery q) {
        return ApiResult.ok(packReturnService.list(q));
    }

    @GetMapping("/pack-return/preview")
    public ApiResult<?> preview(@RequestParam String barcode, @RequestParam(required = false) String deptId) {
        return ApiResult.ok(packReturnService.preview(barcode, deptId));
    }

    @GetMapping("/pack-return/{id}/items")
    public ApiResult<?> items(@PathVariable String id) {
        return ApiResult.ok(packReturnService.items(id));
    }

    @PostMapping("/pack-return")
    public ApiResult<?> save(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(packReturnService.save(body));
    }

    @PostMapping("/pack-return/{id}")
    public ApiResult<?> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        return ApiResult.ok(packReturnService.save(body));
    }

    @PostMapping("/pack-return/{id}/submit")
    public ApiResult<?> submit(@PathVariable String id) {
        return ApiResult.ok(packReturnService.submit(id));
    }

    @PostMapping("/pack-return/{id}/void")
    public ApiResult<?> voidBill(@PathVariable String id) {
        return ApiResult.ok(packReturnService.voidBill(id));
    }

    @DeleteMapping("/pack-return/{id}")
    public ApiResult<?> delete(@PathVariable String id) {
        packReturnService.delete(id);
        return ApiResult.ok();
    }

    @PostMapping("/pack-return/{id}/delete")
    public ApiResult<?> deletePost(@PathVariable String id) {
        packReturnService.delete(id);
        return ApiResult.ok();
    }
}
