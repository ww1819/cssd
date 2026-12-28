package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.ApiResult;
import com.cssd.common.PageQuery;
import com.cssd.eq.DeviceProtocolRegistry;
import com.cssd.his.HisAdapter;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdApplyItem;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdMonitor;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdRecall;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.entity.CssdRecycleItem;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdSterLoadItem;
import com.cssd.infra.entity.CssdWashBatch;
import com.cssd.infra.entity.CssdWashItem;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdApplyItemMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdMonitorMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdSterLoadItemMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.infra.mapper.CssdWashItemMapper;
import com.cssd.security.OrgScope;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FlowController {
    private final RecycleWashPackService recycleWashPackService;
    private final SterMonitorService sterMonitorService;
    private final DistUseService distUseService;
    private final BypassService bypassService;
    private final PrintService printService;
    private final TraceQueryService traceQueryService;
    private final DemoClosedLoopService demoClosedLoopService;
    private final HisAdapter hisAdapter;
    private final DeviceProtocolRegistry protocolRegistry;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdRecycleItemMapper recycleItemMapper;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdWashItemMapper washItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdSterLoadMapper loadMapper;
    private final CssdSterLoadItemMapper loadItemMapper;
    private final CssdMonitorMapper monitorMapper;
    private final CssdApplyBillMapper applyBillMapper;
    private final CssdApplyItemMapper applyItemMapper;
    private final CssdDistBillMapper distBillMapper;
    private final CssdRecallMapper recallMapper;
    private final CssdRecallItemMapper recallItemMapper;
    private final OrgScope orgScope;
    private final StockCountService stockCountService;

    public FlowController(RecycleWashPackService recycleWashPackService, SterMonitorService sterMonitorService,
                          DistUseService distUseService, BypassService bypassService, PrintService printService,
                          TraceQueryService traceQueryService, DemoClosedLoopService demoClosedLoopService,
                          HisAdapter hisAdapter, DeviceProtocolRegistry protocolRegistry,
                          CssdRecycleBillMapper recycleBillMapper, CssdRecycleItemMapper recycleItemMapper,
                          CssdWashBatchMapper washBatchMapper, CssdWashItemMapper washItemMapper,
                          CssdPackInstanceMapper instanceMapper, CssdSterLoadMapper loadMapper,
                          CssdSterLoadItemMapper loadItemMapper, CssdMonitorMapper monitorMapper,
                          CssdApplyBillMapper applyBillMapper, CssdApplyItemMapper applyItemMapper,
                          CssdDistBillMapper distBillMapper,
                          CssdRecallMapper recallMapper, CssdRecallItemMapper recallItemMapper,
                          OrgScope orgScope, StockCountService stockCountService) {
        this.recycleWashPackService = recycleWashPackService;
        this.sterMonitorService = sterMonitorService;
        this.distUseService = distUseService;
        this.bypassService = bypassService;
        this.printService = printService;
        this.traceQueryService = traceQueryService;
        this.demoClosedLoopService = demoClosedLoopService;
        this.hisAdapter = hisAdapter;
        this.protocolRegistry = protocolRegistry;
        this.recycleBillMapper = recycleBillMapper;
        this.recycleItemMapper = recycleItemMapper;
        this.washBatchMapper = washBatchMapper;
        this.washItemMapper = washItemMapper;
        this.instanceMapper = instanceMapper;
        this.loadMapper = loadMapper;
        this.loadItemMapper = loadItemMapper;
        this.monitorMapper = monitorMapper;
        this.applyBillMapper = applyBillMapper;
        this.applyItemMapper = applyItemMapper;
        this.distBillMapper = distBillMapper;
        this.recallMapper = recallMapper;
        this.recallItemMapper = recallItemMapper;
        this.orgScope = orgScope;
        this.stockCountService = stockCountService;
    }

    @PostMapping("/recycle/submit")
    public ApiResult<?> recycle(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.submitRecycle(body));
    }

    /** 预取回收单号，保证常规回收与回收审批使用同一单号规则 */
    @GetMapping("/recycle/next-bill-no")
    public ApiResult<?> recycleNextBillNo() {
        return ApiResult.ok(recycleWashPackService.nextRecycleBillNo());
    }

    /** 提交后若服务端单号与制单号不一致，纠正为主表/明细单号 */
    @PostMapping("/recycle/align-bill-no")
    public ApiResult<?> recycleAlignBillNo(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.alignRecycleBillNo(body));
    }

    @GetMapping("/recycle")
    public ApiResult<?> recycleList(PageQuery q) {
        QueryWrapper<CssdRecycleBill> w = new QueryWrapper<CssdRecycleBill>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        return ApiResult.ok(recycleBillMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    @GetMapping("/recycle/{id}/items")
    public ApiResult<?> recycleItems(@PathVariable String id) {
        CssdRecycleBill bill = recycleBillMapper.selectById(id);
        if (bill == null) {
            throw new com.cssd.common.BizException(404, "回收单不存在");
        }
        orgScope.requireAccess(bill.getOrgId());
        return ApiResult.ok(recycleItemMapper.selectList(new QueryWrapper<CssdRecycleItem>().eq("bill_id", id)));
    }

    /**
     * 清理回收单：默认只保留最新一张，其余软删（含明细）。
     * body.keepBillNo / keepId 可指定保留单。
     */
    @PostMapping("/recycle/purge-others")
    public ApiResult<?> recyclePurgeOthers(@RequestBody(required = false) Map<String, Object> body) {
        String keepBillNo = body == null || body.get("keepBillNo") == null ? "" : String.valueOf(body.get("keepBillNo")).trim();
        String keepId = body == null || body.get("keepId") == null ? "" : String.valueOf(body.get("keepId")).trim();
        QueryWrapper<CssdRecycleBill> purgeW = new QueryWrapper<CssdRecycleBill>().orderByDesc("recyc_at").orderByDesc("created_at");
        orgScope.applyListFilter(purgeW);
        List<CssdRecycleBill> all = recycleBillMapper.selectList(purgeW);
        if (all == null || all.isEmpty()) {
            return ApiResult.ok(Map.of("deleted", 0, "keptBillNo", ""));
        }
        CssdRecycleBill keep = null;
        if (!keepBillNo.isEmpty()) {
            keep = all.stream().filter(b -> keepBillNo.equals(b.getBillNo())).findFirst().orElse(null);
        }
        if (keep == null && !keepId.isEmpty()) {
            keep = all.stream().filter(b -> keepId.equals(b.getId())).findFirst().orElse(null);
        }
        if (keep == null) {
            keep = all.get(0);
        }
        int deleted = 0;
        for (CssdRecycleBill bill : all) {
            if (bill.getId() != null && bill.getId().equals(keep.getId())) {
                continue;
            }
            recycleItemMapper.delete(new QueryWrapper<CssdRecycleItem>().eq("bill_id", bill.getId()));
            recycleBillMapper.deleteById(bill.getId());
            deleted++;
        }
        return ApiResult.ok(Map.of("deleted", deleted, "keptBillNo", keep.getBillNo() == null ? "" : keep.getBillNo()));
    }

    /** 回收审批：未审核(submitted) -> 已审核 */
    @PostMapping("/recycle/{id}/approve")
    public ApiResult<?> recycleApprove(@PathVariable String id) {
        CssdRecycleBill bill = recycleBillMapper.selectById(id);
        if (bill == null || (bill.getIsDeleted() != null && bill.getIsDeleted() == 1)) {
            throw new com.cssd.common.BizException(404, "回收单不存在");
        }
        orgScope.requireAccess(bill.getOrgId());
        String raw = bill.getBillStatus() == null ? "" : bill.getBillStatus().trim();
        String st = raw.toLowerCase();
        if (!"submitted".equals(st) && !"已提交".equals(raw) && !"未审核".equals(raw)) {
            throw new com.cssd.common.BizException(400, "仅未审核单据可审核");
        }
        bill.setBillStatus("approved");
        recycleBillMapper.updateById(bill);
        return ApiResult.ok(bill);
    }

    /** 预取清洗批单号 */
    @GetMapping("/wash/next-bill-no")
    public ApiResult<?> washNextBillNo() {
        return ApiResult.ok(recycleWashPackService.nextWashBillNo());
    }

    @PostMapping("/wash")
    public ApiResult<?> wash(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.saveWash(body));
    }

    @PostMapping("/wash/{id}/start")
    public ApiResult<?> washStart(@PathVariable String id) {
        return ApiResult.ok(recycleWashPackService.startWash(id));
    }

    @PostMapping("/wash/{id}/update")
    public ApiResult<?> washUpdate(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.updateWash(id, body));
    }

    @PostMapping("/wash/{id}/delete")
    public ApiResult<?> washDelete(@PathVariable String id) {
        recycleWashPackService.deleteWash(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/wash/{id}/finish")
    public ApiResult<?> washFinish(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.finishWash(id, body));
    }

    @PostMapping("/wash/{id}/check")
    public ApiResult<?> washCheck(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.checkWash(id, body));
    }

    @PostMapping("/wash/{id}/rewash")
    public ApiResult<?> rewash(@PathVariable String id) {
        return ApiResult.ok(recycleWashPackService.rewash(id));
    }

    @GetMapping("/wash")
    public ApiResult<?> washList(PageQuery q) {
        recycleWashPackService.syncWashFinishedByTime();
        QueryWrapper<CssdWashBatch> w = new QueryWrapper<CssdWashBatch>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        return ApiResult.ok(washBatchMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    /** 已被有效清洗批引用的回收明细，供引用回收单判重 */
    @GetMapping("/wash/referenced-items")
    public ApiResult<?> washReferencedItems() {
        return ApiResult.ok(recycleWashPackService.referencedRecycleItems());
    }

    @GetMapping("/wash/{id}/items")
    public ApiResult<?> washItems(@PathVariable String id) {
        CssdWashBatch batch = washBatchMapper.selectById(id);
        if (batch == null) {
            throw new com.cssd.common.BizException(404, "清洗批不存在");
        }
        orgScope.requireAccess(batch.getOrgId());
        return ApiResult.ok(washItemMapper.selectList(new QueryWrapper<CssdWashItem>().eq("batch_id", id)));
    }

    @PostMapping("/pack")
    public ApiResult<?> pack(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.pack(body));
    }

    /** 可配包/引用清洗单明细：列出未作废清洗单，状态为未清洗/清洗中/已清洗；仅已结束且检测合格且剩余>0可打包 */
    @GetMapping("/pack/packable")
    public ApiResult<?> packable() {
        return ApiResult.ok(recycleWashPackService.packableItems());
    }

    @GetMapping("/pack/{id}/items")
    public ApiResult<?> packItems(@PathVariable String id) {
        return ApiResult.ok(recycleWashPackService.packItems(id));
    }

    @PostMapping("/pack/{id}/update")
    public ApiResult<?> packUpdate(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.updatePack(id, body));
    }

    @PostMapping("/pack/{id}/check")
    public ApiResult<?> packCheck(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(recycleWashPackService.checkPack(id, body));
    }

    @PostMapping("/pack/{id}/void")
    public ApiResult<?> packVoid(@PathVariable String id) {
        return ApiResult.ok(recycleWashPackService.voidPack(id));
    }

    @PostMapping("/instances/{id}/isolate")
    public ApiResult<?> isolate(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.isolate(id, true));
    }

    @PostMapping("/instances/{id}/unisolate")
    public ApiResult<?> unisolate(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.isolate(id, false));
    }

    @GetMapping("/instances")
    public ApiResult<?> instances(PageQuery q) {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        if (q.getStatus() != null && !q.getStatus().isBlank()) {
            w.eq("status", q.getStatus());
        }
        if (q.getWarehouseId() != null && !q.getWarehouseId().isBlank()) {
            w.eq("warehouse_id", q.getWarehouseId());
        }
        if (q.getKeyword() != null && !q.getKeyword().isBlank()) {
            w.and(x -> x.like("barcode", q.getKeyword()).or().like("template_name", q.getKeyword())
                    .or().like("template_code", q.getKeyword()));
        }
        repairConfirmedWarehouseStock();
        return ApiResult.ok(instanceMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    @GetMapping("/dept/stock")
    public ApiResult<?> deptStock() {
        repairConfirmedWarehouseStock();
        return ApiResult.ok(distUseService.deptStockPacks());
    }

    @GetMapping("/dept/receive")
    public ApiResult<?> deptPendingReceive() {
        repairConfirmedWarehouseStock();
        return ApiResult.ok(distUseService.deptPendingReceiveRows());
    }

    @PostMapping("/dept/receive")
    public ApiResult<?> deptReceive(@RequestBody Map<String, Object> body) {
        Object raw = body == null ? null : body.get("instanceIds");
        List<String> ids = new java.util.ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item != null && !String.valueOf(item).isBlank()) {
                    ids.add(String.valueOf(item));
                }
            }
        }
        return ApiResult.ok(distUseService.receiveDeptPacks(ids));
    }

    @GetMapping("/dept/use-trace")
    public ApiResult<?> deptUseTrace() {
        repairConfirmedWarehouseStock();
        return ApiResult.ok(distUseService.deptUseTraceRows());
    }

    @GetMapping("/dept/use-reg")
    public ApiResult<?> deptUseRegList() {
        repairConfirmedWarehouseStock();
        return ApiResult.ok(distUseService.deptUseRegList());
    }

    @GetMapping("/dept/use-reg/{id}")
    public ApiResult<?> deptUseRegDetail(@PathVariable String id) {
        return ApiResult.ok(distUseService.deptUseRegDetail(id));
    }

    @PostMapping("/dept/use-reg/{id}/scan")
    public ApiResult<?> deptUseRegScan(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResult.ok(distUseService.scanUseReg(id, body == null ? null : body.get("barcode")));
    }

    @PostMapping("/dept/use-reg/{id}/confirm")
    public ApiResult<?> deptUseRegConfirm(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.confirmUseReg(id, body));
    }

    @PostMapping("/dept/use-reg/{id}/cancel")
    public ApiResult<?> deptUseRegCancel(@PathVariable String id) {
        return ApiResult.ok(distUseService.cancelUseReg(id));
    }

    @PostMapping("/ster")
    public ApiResult<?> ster(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(sterMonitorService.createLoad(body));
    }

    @PostMapping("/ster/{id}/update")
    public ApiResult<?> sterUpdate(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(sterMonitorService.updateLoad(id, body));
    }

    @PostMapping("/ster/{id}/items")
    public ApiResult<?> sterAdd(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResult.ok(sterMonitorService.addItem(id, body.get("barcode")));
    }

    @PostMapping("/ster/{id}/items/{itemId}/remove")
    public ApiResult<?> sterRemove(@PathVariable String id, @PathVariable String itemId) {
        sterMonitorService.removeItem(id, itemId);
        return ApiResult.ok();
    }

    @PostMapping("/ster/{id}/confirm-load")
    public ApiResult<?> sterConfirmLoad(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.confirmLoad(id));
    }

    @PostMapping("/ster/{id}/start")
    public ApiResult<?> sterStart(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.start(id));
    }

    @PostMapping("/ster/{id}/finish")
    public ApiResult<?> sterFinish(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(sterMonitorService.finish(id, body));
    }

    @PostMapping("/ster/{id}/review")
    public ApiResult<?> sterReview(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.review(id));
    }

    @PostMapping("/ster/{id}/store")
    public ApiResult<?> sterStore(@PathVariable String id, @RequestBody(required = false) Map<String, String> body) {
        String warehouseId = body == null ? null : body.get("warehouseId");
        return ApiResult.ok(sterMonitorService.storeLoad(id, warehouseId));
    }

    @PostMapping("/ster/{id}/count")
    public ApiResult<?> sterCount(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.countLoad(id));
    }

    @GetMapping("/stock-count/next-bill-no")
    public ApiResult<?> stockCountNextBillNo() {
        return ApiResult.ok(stockCountService.nextBillNo());
    }

    @GetMapping("/stock-count")
    public ApiResult<?> stockCountList(PageQuery q) {
        return ApiResult.ok(stockCountService.list(q));
    }

    @GetMapping("/stock-count/{id}")
    public ApiResult<?> stockCountDetail(@PathVariable String id) {
        return ApiResult.ok(stockCountService.detail(id));
    }

    @PostMapping("/stock-count")
    public ApiResult<?> stockCountSave(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(stockCountService.save(body));
    }

    @PostMapping("/stock-count/{id}/submit")
    public ApiResult<?> stockCountSubmit(@PathVariable String id) {
        return ApiResult.ok(stockCountService.submit(id));
    }

    @PostMapping("/stock-count/{id}/adjust")
    public ApiResult<?> stockCountAdjust(@PathVariable String id) {
        return ApiResult.ok(stockCountService.adjustProfitLoss(id));
    }

    @DeleteMapping("/stock-count/{id}")
    public ApiResult<?> stockCountDelete(@PathVariable String id) {
        stockCountService.delete(id);
        return ApiResult.ok();
    }

    @PostMapping("/stock-count/{id}/delete")
    public ApiResult<?> stockCountDeletePost(@PathVariable String id) {
        stockCountService.delete(id);
        return ApiResult.ok();
    }

    @PostMapping("/ster/{id}/release")
    public ApiResult<?> sterRelease(@PathVariable String id) {
        return ApiResult.ok(sterMonitorService.release(id));
    }

    @PostMapping("/ster/wet-fail")
    public ApiResult<?> wetFail(@RequestBody Map<String, String> body) {
        return ApiResult.ok(sterMonitorService.wetFail(body.get("instanceId"), body.get("reason")));
    }

    @GetMapping("/ster")
    public ApiResult<?> sterList(PageQuery q) {
        QueryWrapper<CssdSterLoad> w = new QueryWrapper<CssdSterLoad>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        return ApiResult.ok(loadMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    @GetMapping("/ster/{id}/items")
    public ApiResult<?> sterItems(@PathVariable String id) {
        CssdSterLoad load = loadMapper.selectById(id);
        if (load == null) {
            throw new com.cssd.common.BizException(404, "灭菌锅次不存在");
        }
        orgScope.requireAccess(load.getOrgId());
        return ApiResult.ok(loadItemMapper.selectList(new QueryWrapper<CssdSterLoadItem>().eq("load_id", id)));
    }

    @PostMapping("/monitor")
    public ApiResult<?> monitor(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(sterMonitorService.submitMonitor(body));
    }

    @GetMapping("/monitor")
    public ApiResult<?> monitorList(PageQuery q) {
        QueryWrapper<CssdMonitor> w = new QueryWrapper<CssdMonitor>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        return ApiResult.ok(monitorMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    @PostMapping("/store")
    public ApiResult<?> store(@RequestBody Map<String, String> body) {
        return ApiResult.ok(sterMonitorService.store(body.get("barcode")));
    }

    @PostMapping("/apply")
    public ApiResult<?> apply(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.submitApply(body));
    }

    @PostMapping("/apply/{id}")
    public ApiResult<?> updateApply(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.updateApply(id, body));
    }

    @PostMapping("/apply/{id}/submit")
    public ApiResult<?> submitApply(@PathVariable String id) {
        return ApiResult.ok(distUseService.submitDraftApply(id));
    }

    @PostMapping("/apply/{id}/void")
    public ApiResult<?> voidApply(@PathVariable String id) {
        return ApiResult.ok(distUseService.voidSubmittedApply(id));
    }

    @PostMapping("/apply/{id}/surgery-cancel")
    public ApiResult<?> markApplySurgeryCancel(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body) {
        boolean cancel = body == null || body.get("cancel") == null || Boolean.TRUE.equals(body.get("cancel"))
                || "1".equals(String.valueOf(body.get("cancel")))
                || "true".equalsIgnoreCase(String.valueOf(body.get("cancel")));
        if (body != null && body.get("cancel") != null
                && (Boolean.FALSE.equals(body.get("cancel"))
                || "0".equals(String.valueOf(body.get("cancel")))
                || "false".equalsIgnoreCase(String.valueOf(body.get("cancel"))))) {
            cancel = false;
        }
        return ApiResult.ok(distUseService.markSurgeryCancel(id, cancel));
    }

    @PostMapping("/apply/{id}/urgent")
    public ApiResult<?> markApplyUrgent(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body) {
        boolean urgent = body == null || body.get("urgent") == null || Boolean.TRUE.equals(body.get("urgent"))
                || "1".equals(String.valueOf(body.get("urgent")))
                || "true".equalsIgnoreCase(String.valueOf(body.get("urgent")));
        if (body != null && body.get("urgent") != null
                && (Boolean.FALSE.equals(body.get("urgent"))
                || "0".equals(String.valueOf(body.get("urgent")))
                || "false".equalsIgnoreCase(String.valueOf(body.get("urgent"))))) {
            urgent = false;
        }
        return ApiResult.ok(distUseService.markUrgent(id, urgent));
    }

    @DeleteMapping("/apply/{id}")
    public ApiResult<?> deleteApply(@PathVariable String id) {
        distUseService.deleteDraftApply(id);
        return ApiResult.ok();
    }

    @PostMapping("/apply/{id}/delete")
    public ApiResult<?> deleteApplyPost(@PathVariable String id) {
        distUseService.deleteDraftApply(id);
        return ApiResult.ok();
    }

    @GetMapping("/apply")
    public ApiResult<?> applyList(PageQuery q) {
        QueryWrapper<CssdApplyBill> w = new QueryWrapper<CssdApplyBill>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        Page<CssdApplyBill> page = applyBillMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w);
        distUseService.fillMissingFormNos(page.getRecords());
        repairConfirmedWarehouseStock();
        return ApiResult.ok(page);
    }

    @GetMapping("/apply/{id}/items")
    public ApiResult<?> applyItems(@PathVariable String id) {
        CssdApplyBill bill = applyBillMapper.selectById(id);
        if (bill == null) {
            throw new com.cssd.common.BizException(404, "发放登记不存在");
        }
        orgScope.requireAccess(bill.getOrgId());
        return ApiResult.ok(applyItemMapper.selectList(new QueryWrapper<CssdApplyItem>().eq("bill_id", id).orderByAsc("line_no")));
    }

    @GetMapping("/apply/{id}/issued")
    public ApiResult<?> applyIssued(@PathVariable String id) {
        CssdApplyBill bill = applyBillMapper.selectById(id);
        if (bill != null) {
            try {
                distUseService.repairConfirmedWarehouseApply(bill);
            } catch (RuntimeException ignored) {
                // print can still fall back when stock cannot be issued
            }
        }
        return ApiResult.ok(distUseService.issuedPacks(id));
    }

    @PostMapping("/dist")
    public ApiResult<?> dist(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.issue(body));
    }

    @PostMapping("/dist/{id}/receive")
    public ApiResult<?> receive(@PathVariable String id) {
        return ApiResult.ok(distUseService.receive(id));
    }

    @PostMapping("/dist/return")
    public ApiResult<?> ret(@RequestBody Map<String, String> body) {
        return ApiResult.ok(distUseService.returnUnused(body.get("barcode")));
    }

    @GetMapping("/dist")
    public ApiResult<?> distList(PageQuery q) {
        QueryWrapper<CssdDistBill> w = new QueryWrapper<CssdDistBill>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        return ApiResult.ok(distBillMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    @PostMapping("/use/pre")
    public ApiResult<?> pre(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.preCheck(body));
    }

    @PostMapping("/use/post")
    public ApiResult<?> post(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.postCheck(body));
    }

    @PostMapping("/use/correct-patient")
    public ApiResult<?> correct(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(distUseService.correctPatient(String.valueOf(body.get("instanceId")), body));
    }

    @PostMapping("/loan")
    public ApiResult<?> loan(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(bypassService.loan(body));
    }

    @PostMapping("/external")
    public ApiResult<?> external(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(bypassService.externalRegister(body));
    }

    @PostMapping("/external/vendor-take")
    public ApiResult<?> vendorTake(@RequestBody Map<String, String> body) {
        return ApiResult.ok(bypassService.vendorTake(body.get("barcode")));
    }

    @PostMapping("/once/io")
    public ApiResult<?> onceIo(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(bypassService.onceIo(body));
    }

    @PostMapping("/once/lots/{id}/block")
    public ApiResult<?> blockLot(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResult.ok(bypassService.blockLot(id, body.get("reason")));
    }

    @PostMapping("/print")
    public ApiResult<?> print(@RequestBody Map<String, Object> body) {
        String barcode = String.valueOf(body.get("barcode"));
        String phase = String.valueOf(body.getOrDefault("phase", "process"));
        boolean rfid = Boolean.TRUE.equals(body.get("writeRfid"));
        return ApiResult.ok(printService.printInstance(barcode, phase, rfid));
    }

    @GetMapping("/trace")
    public ApiResult<?> trace(@RequestParam String code, @RequestParam(required = false) String loadId) {
        return ApiResult.ok(traceQueryService.byCode(code, loadId));
    }

    @GetMapping("/alerts")
    public ApiResult<?> alerts() {
        return ApiResult.ok(traceQueryService.alerts());
    }

    @GetMapping("/recall")
    public ApiResult<?> recalls(PageQuery q) {
        QueryWrapper<CssdRecall> w = new QueryWrapper<CssdRecall>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        return ApiResult.ok(recallMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w));
    }

    @GetMapping("/recall/{id}/items")
    public ApiResult<?> recallItems(@PathVariable String id) {
        CssdRecall recall = recallMapper.selectById(id);
        if (recall == null) {
            throw new com.cssd.common.BizException(404, "召回单不存在");
        }
        orgScope.requireAccess(recall.getOrgId());
        return ApiResult.ok(recallItemMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.cssd.infra.entity.CssdRecallItem>()
                        .eq("recall_id", id)));
    }

    @PostMapping("/recall/return")
    public ApiResult<?> recallReturn(@RequestBody Map<String, String> body) {
        return ApiResult.ok(sterMonitorService.confirmReturn(body.get("barcode")));
    }

    @GetMapping("/his/patients")
    public ApiResult<?> hisPatients(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(hisAdapter.searchPatients(keyword));
    }

    @GetMapping("/eq/protocols")
    public ApiResult<?> protocols() {
        return ApiResult.ok(protocolRegistry.list());
    }

    @PostMapping("/demo/run-closed-loop")
    public ApiResult<?> demo() {
        return ApiResult.ok(demoClosedLoopService.run());
    }

    private void repairConfirmedWarehouseStock() {
        QueryWrapper<CssdApplyBill> w = new QueryWrapper<CssdApplyBill>()
                .in("bill_status", "submitted", "partial", "closed")
                .isNotNull("warehouse_id")
                .ne("warehouse_id", "");
        orgScope.applyListFilter(w);
        for (CssdApplyBill bill : applyBillMapper.selectList(w)) {
            try {
                distUseService.repairConfirmedWarehouseApply(bill);
            } catch (RuntimeException ignored) {
                // keep query readable when historical stock cannot be issued
            }
        }
    }
}
