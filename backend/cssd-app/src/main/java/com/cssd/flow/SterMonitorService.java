package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdDevice;
import com.cssd.infra.entity.CssdDeviceProgram;
import com.cssd.infra.entity.CssdMonitor;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdRecall;
import com.cssd.infra.entity.CssdRecallItem;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdSterLoadItem;
import com.cssd.infra.entity.CssdWarehouse;
import com.cssd.infra.mapper.CssdDeviceMapper;
import com.cssd.infra.mapper.CssdDeviceProgramMapper;
import com.cssd.infra.mapper.CssdMonitorMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
import com.cssd.infra.mapper.CssdSterLoadItemMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.LoginUser;
import com.cssd.sys.DictConfigController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
public class SterMonitorService {
    private final FlowSupport support;
    private final CssdSterLoadMapper loadMapper;
    private final CssdSterLoadItemMapper loadItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdDeviceMapper deviceMapper;
    private final CssdDeviceProgramMapper programMapper;
    private final CssdMonitorMapper monitorMapper;
    private final CssdRecallMapper recallMapper;
    private final CssdRecallItemMapper recallItemMapper;
    private final RecallService recallService;
    private final CssdWarehouseMapper warehouseMapper;
    private final DictConfigController configs;
    private final ObjectMapper objectMapper;

    public SterMonitorService(FlowSupport support, CssdSterLoadMapper loadMapper, CssdSterLoadItemMapper loadItemMapper,
                              CssdPackInstanceMapper instanceMapper, CssdDeviceMapper deviceMapper,
                              CssdDeviceProgramMapper programMapper, CssdMonitorMapper monitorMapper,
                              CssdRecallMapper recallMapper, CssdRecallItemMapper recallItemMapper,
                              RecallService recallService,
                              CssdWarehouseMapper warehouseMapper, DictConfigController configs, ObjectMapper objectMapper) {
        this.support = support;
        this.loadMapper = loadMapper;
        this.loadItemMapper = loadItemMapper;
        this.instanceMapper = instanceMapper;
        this.deviceMapper = deviceMapper;
        this.programMapper = programMapper;
        this.monitorMapper = monitorMapper;
        this.recallMapper = recallMapper;
        this.recallItemMapper = recallItemMapper;
        this.recallService = recallService;
        this.warehouseMapper = warehouseMapper;
        this.configs = configs;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CssdSterLoad createLoad(Map<String, Object> body) {
        LoginUser user = support.user();
        CssdDevice device = deviceMapper.selectById(String.valueOf(body.get("deviceId")));
        if (device == null || Integer.valueOf(0).equals(device.getIsActive())) {
            throw new BizException("灭菌器不可用");
        }
        support.requireOrg(device.getOrgId());
        CssdSterLoad load = new CssdSterLoad();
        load.setId(support.id());
        String loadOrgId = support.writeOrgId(device.getOrgId());
        load.setOrgId(loadOrgId);
        load.setOrgCode(support.orgCodeOf(loadOrgId));
        load.setLoadNo(support.billNo("MJ"));
        load.setLoadStatus("draft");
        load.setDeviceId(device.getId());
        load.setDeviceCode(device.getDeviceCode());
        load.setDeviceName(device.getDeviceName());
        load.setDeviceNo(device.getDeviceNo());
        load.setSterTempClass(device.getSterTempClass());
        if (body.get("programId") != null) {
            CssdDeviceProgram p = programMapper.selectById(String.valueOf(body.get("programId")));
            if (p != null) {
                load.setProgramId(p.getId());
                load.setProgramCode(p.getProgramCode());
                load.setProgramName(p.getProgramName());
            }
        }
        load.setOperatorId(user.getStaffId());
        load.setOperatorNo(user.getStaffNo());
        load.setOperatorName(user.getStaffName());
        load.setMainLoadDesc(str(body.get("mainLoadDesc")));
        load.setRemark(str(body.get("remark")));
        applyLoadDates(load, body);
        applyLoadMonitors(load, body);
        load.setReleaseStatus("pending");
        loadMapper.insert(load);
        return load;
    }

    @Transactional
    public CssdSterLoad updateLoad(String loadId, Map<String, Object> body) {
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"draft".equals(load.getLoadStatus())) {
            throw new BizException("仅草稿锅次可保存");
        }
        support.requireOrg(load.getOrgId());
        if (body.get("deviceId") != null && !String.valueOf(body.get("deviceId")).isBlank()) {
            CssdDevice device = deviceMapper.selectById(String.valueOf(body.get("deviceId")));
            if (device == null || Integer.valueOf(0).equals(device.getIsActive())) {
                throw new BizException("灭菌器不可用");
            }
            support.requireOrg(device.getOrgId());
            load.setDeviceId(device.getId());
            load.setDeviceCode(device.getDeviceCode());
            load.setDeviceName(device.getDeviceName());
            load.setDeviceNo(device.getDeviceNo());
            load.setSterTempClass(device.getSterTempClass());
        }
        String programId = str(body.get("programId"));
        if (programId == null || programId.isBlank()) {
            load.setProgramId(null);
            load.setProgramCode(null);
            load.setProgramName(null);
        } else {
            CssdDeviceProgram p = programMapper.selectById(programId);
            if (p != null) {
                load.setProgramId(p.getId());
                load.setProgramCode(p.getProgramCode());
                load.setProgramName(p.getProgramName());
            }
        }
        if (body.containsKey("mainLoadDesc")) {
            load.setMainLoadDesc(str(body.get("mainLoadDesc")));
        }
        if (body.containsKey("remark")) {
            load.setRemark(str(body.get("remark")));
        }
        applyLoadDates(load, body);
        applyLoadMonitors(load, body);
        loadMapper.updateById(load);
        syncItems(loadId, body.get("barcodes"));
        return loadMapper.selectById(loadId);
    }

    @Transactional
    public CssdSterLoadItem addItem(String loadId, String barcode) {
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"draft".equals(load.getLoadStatus())) {
            throw new BizException("仅草稿锅次可装载");
        }
        support.requireOrg(load.getOrgId());
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode));
        if (inst == null) {
            throw new BizException("包不存在");
        }
        support.requireOrg(inst.getOrgId());
        if (!"loan".equals(inst.getPackCategory())) {
            support.requireStatus(inst, "checked");
        } else if (!"checked".equals(inst.getStatus()) && !"packed".equals(inst.getStatus())) {
            throw new BizException("寄消包状态不可装锅");
        }
        String packMethod = inst.getSterMethod();
        if (packMethod == null || packMethod.isBlank()) {
            packMethod = "normal";
        }
        boolean packNormal = "normal".equalsIgnoreCase(packMethod) || "常温".equals(packMethod);
        if (!packNormal && load.getSterTempClass() != null
                && !packMethod.equals(load.getSterTempClass())) {
            throw new BizException("灭菌方式与设备类型不匹配");
        }
        CssdSterLoadItem item = new CssdSterLoadItem();
        item.setId(support.id());
        item.setLoadId(load.getId());
        item.setLoadNo(load.getLoadNo());
        long cnt = loadItemMapper.selectCount(new LambdaQueryWrapper<CssdSterLoadItem>().eq(CssdSterLoadItem::getLoadId, loadId));
        item.setLineNo((int) cnt + 1);
        item.setInstanceId(inst.getId());
        item.setBarcode(inst.getBarcode());
        item.setTemplateId(inst.getTemplateId());
        item.setTemplateCode(inst.getTemplateCode());
        item.setTemplateName(inst.getTemplateName());
        item.setPackCategory(inst.getPackCategory());
        item.setIsImplant(inst.getIsImplant());
        item.setDeviceId(load.getDeviceId());
        item.setDeviceCode(load.getDeviceCode());
        item.setDeviceName(load.getDeviceName());
        item.setDeviceNo(load.getDeviceNo());
        loadItemMapper.insert(item);
        if (Integer.valueOf(1).equals(inst.getIsImplant())) {
            load.setHasImplant(1);
            loadMapper.updateById(load);
        }
        return item;
    }

    @Transactional
    public void removeItem(String loadId, String itemId) {
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"draft".equals(load.getLoadStatus())) {
            throw new BizException("灭菌开始后锁定明细");
        }
        loadItemMapper.deleteById(itemId);
    }

    @Transactional
    public CssdSterLoad confirmLoad(String loadId) {
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"draft".equals(load.getLoadStatus())) {
            throw new BizException("仅待装载锅次可确认装载");
        }
        support.requireOrg(load.getOrgId());
        if (items(loadId).isEmpty()) {
            throw new BizException("请先装载器械包");
        }
        OffsetDateTime loadedAt = support.now();
        OffsetDateTime startedAt = load.getStartedAt() == null ? loadedAt : load.getStartedAt();
        int confirmed = loadMapper.update(null, new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .eq(CssdSterLoad::getLoadStatus, "draft")
                .set(CssdSterLoad::getLoadStatus, "loaded")
                .set(CssdSterLoad::getLoadedAt, loadedAt)
                .set(CssdSterLoad::getStartedAt, startedAt));
        if (confirmed != 1) {
            throw new BizException("仅待装载锅次可确认装载");
        }
        load.setLoadStatus("loaded");
        load.setLoadedAt(loadedAt);
        load.setStartedAt(startedAt);
        return load;
    }

    @Transactional
    public CssdSterLoad start(String loadId) {
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || (!"draft".equals(load.getLoadStatus()) && !"loaded".equals(load.getLoadStatus()))) {
            throw new BizException("仅已装载锅次可开始灭菌");
        }
        support.requireOrg(load.getOrgId());
        if (items(loadId).isEmpty()) {
            throw new BizException("请先装载器械包");
        }
        if (clinicalLoad(load) && "high".equals(load.getSterTempClass()) && !bdPassToday(load.getDeviceId())) {
            throw new BizException("高温灭菌器当日无合格BD，禁止开始临床锅次");
        }
        if (deviceBlocked(load.getDeviceId())) {
            throw new BizException("该灭菌器生物失败后尚未再次合格，禁止临床锅");
        }
        OffsetDateTime now = support.now();
        OffsetDateTime startedAt = load.getStartedAt() == null ? now : load.getStartedAt();
        OffsetDateTime loadedAt = load.getLoadedAt() == null ? now : load.getLoadedAt();
        int started = loadMapper.update(null, new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .in(CssdSterLoad::getLoadStatus, "draft", "loaded")
                .set(CssdSterLoad::getLoadStatus, "running")
                .set(CssdSterLoad::getStartedAt, startedAt)
                .set(CssdSterLoad::getLoadedAt, loadedAt)
                .set(CssdSterLoad::getSterStartedAt, now));
        if (started != 1) {
            throw new BizException("仅已装载锅次可开始灭菌");
        }
        load.setLoadStatus("running");
        load.setStartedAt(startedAt);
        load.setLoadedAt(loadedAt);
        load.setSterStartedAt(now);
        for (CssdSterLoadItem it : items(loadId)) {
            CssdPackInstance inst = instanceMapper.selectById(it.getInstanceId());
            if (inst == null) {
                throw new BizException("包不存在");
            }
            support.requireOrg(inst.getOrgId());
            if (!"loan".equals(inst.getPackCategory())) {
                support.requireStatus(inst, "checked");
            } else if (!"checked".equals(inst.getStatus()) && !"packed".equals(inst.getStatus())) {
                throw new BizException("寄消包状态不可装锅");
            }
            int instUpdated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, inst.getStatus())
                    .set(CssdPackInstance::getStatus, "in_ster")
                    .set(CssdPackInstance::getSterLoadId, load.getId())
                    .set(CssdPackInstance::getSterLoadNo, load.getLoadNo())
                    .set(CssdPackInstance::getDeviceId, load.getDeviceId())
                    .set(CssdPackInstance::getDeviceCode, load.getDeviceCode())
                    .set(CssdPackInstance::getDeviceName, load.getDeviceName())
                    .set(CssdPackInstance::getDeviceNo, load.getDeviceNo())
                    .set(CssdPackInstance::getProgramId, load.getProgramId())
                    .set(CssdPackInstance::getProgramCode, load.getProgramCode())
                    .set(CssdPackInstance::getProgramName, load.getProgramName()));
            if (instUpdated != 1) {
                throw new BizException("包状态已变化，不能开始灭菌: " + inst.getBarcode());
            }
        }
        return load;
    }

    @Transactional
    public CssdSterLoad finish(String loadId, Map<String, Object> body) {
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"running".equals(load.getLoadStatus())) {
            throw new BizException("仅进行中锅次可结束");
        }
        LocalDate sterDate = body.get("sterilizeDate") != null
                ? LocalDate.parse(String.valueOf(body.get("sterilizeDate")))
                : LocalDate.now();
        OffsetDateTime finishedAt = support.now();
        String reviewStatus = load.getReviewStatus() == null || load.getReviewStatus().isBlank()
                ? "pending" : load.getReviewStatus();
        String paramsJson = load.getParamsJson();
        if (body.get("paramsJson") != null) {
            try {
                paramsJson = objectMapper.writeValueAsString(body.get("paramsJson"));
            } catch (Exception e) {
                paramsJson = String.valueOf(body.get("paramsJson"));
            }
        }
        String reportUrl = str(body.get("reportUrl"));
        int finished = loadMapper.update(null, new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .eq(CssdSterLoad::getLoadStatus, "running")
                .set(CssdSterLoad::getLoadStatus, "finished")
                .set(CssdSterLoad::getFinishedAt, finishedAt)
                .set(CssdSterLoad::getReviewStatus, reviewStatus)
                .set(CssdSterLoad::getSterilizeDate, sterDate)
                .set(CssdSterLoad::getParamsJson, paramsJson)
                .set(CssdSterLoad::getReportUrl, reportUrl));
        if (finished != 1) {
            throw new BizException("仅进行中锅次可结束");
        }
        load.setLoadStatus("finished");
        load.setFinishedAt(finishedAt);
        load.setReviewStatus(reviewStatus);
        load.setSterilizeDate(sterDate);
        load.setParamsJson(paramsJson);
        load.setReportUrl(reportUrl);
        for (CssdSterLoadItem it : items(loadId)) {
            CssdPackInstance inst = instanceMapper.selectById(it.getInstanceId());
            if (inst == null) {
                throw new BizException("包不存在");
            }
            int days = inst.getShelfLifeDays() == null ? 14 : inst.getShelfLifeDays();
            LocalDate expireDate = sterDate.plusDays(days);
            int instUpdated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "in_ster")
                    .set(CssdPackInstance::getStatus, "ster_done")
                    .set(CssdPackInstance::getSterilizedAt, finishedAt)
                    .set(CssdPackInstance::getSterilizeDate, sterDate)
                    .set(CssdPackInstance::getExpireDate, expireDate));
            if (instUpdated != 1) {
                throw new BizException("包状态已变化，不能结束灭菌: " + inst.getBarcode());
            }
            it.setSterilizeDate(sterDate);
            it.setExpireDate(expireDate);
            loadItemMapper.updateById(it);
        }
        return load;
    }

    @Transactional
    public CssdPackInstance wetFail(String instanceId, String reason) {
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        if (inst == null) {
            throw new BizException("实例不存在");
        }
        support.requireOrg(inst.getOrgId());
        if (!"in_ster".equals(inst.getStatus()) && !"ster_done".equals(inst.getStatus())) {
            throw new BizException("仅灭菌中或灭菌完成的包可登记湿包失败");
        }
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .in(CssdPackInstance::getStatus, "in_ster", "ster_done")
                .set(CssdPackInstance::getStatus, "ster_failed")
                .set(CssdPackInstance::getRemark, reason));
        if (updated != 1) {
            throw new BizException("包状态已变化，不能登记湿包失败: " + inst.getBarcode());
        }
        inst.setStatus("ster_failed");
        inst.setRemark(reason);
        return inst;
    }

    @Transactional
    public CssdMonitor submitMonitor(Map<String, Object> body) {
        LoginUser user = support.user();
        CssdDevice device = deviceMapper.selectById(String.valueOf(body.get("deviceId")));
        if (device == null) {
            throw new BizException("设备不存在");
        }
        support.requireOrg(device.getOrgId());
        CssdMonitor m = new CssdMonitor();
        m.setId(support.id());
        String monitorOrgId = support.writeOrgId(device.getOrgId());
        m.setOrgId(monitorOrgId);
        m.setOrgCode(support.orgCodeOf(monitorOrgId));
        m.setMonitorNo(support.billNo("JC"));
        m.setMonitorKind(str(body.get("monitorKind")));
        m.setMonitorStatus("submitted");
        m.setDeviceId(device.getId());
        m.setDeviceCode(device.getDeviceCode());
        m.setDeviceName(device.getDeviceName());
        m.setDeviceNo(device.getDeviceNo());
        m.setLoadId(str(body.get("loadId")));
        if (m.getLoadId() != null) {
            CssdSterLoad load = loadMapper.selectById(m.getLoadId());
            if (load != null) {
                m.setLoadNo(load.getLoadNo());
            }
        }
        m.setMonitorDate(body.get("monitorDate") != null
                ? LocalDate.parse(String.valueOf(body.get("monitorDate"))) : LocalDate.now());
        m.setResultCode(str(body.getOrDefault("resultCode", "pass")));
        m.setResultAt(support.now());
        m.setOperatorId(user.getStaffId());
        m.setOperatorNo(user.getStaffNo());
        m.setOperatorName(user.getStaffName());
        m.setReportUrl(str(body.get("reportUrl")));
        monitorMapper.insert(m);
        if (m.getLoadId() != null) {
            CssdSterLoad load = loadMapper.selectById(m.getLoadId());
            if (load != null) {
                switch (m.getMonitorKind()) {
                    case "pcd" -> load.setPcdResult(m.getResultCode());
                    case "bio" -> load.setBioResult(m.getResultCode());
                    case "chem" -> load.setChemResult(m.getResultCode());
                    case "bd" -> load.setBdResult(m.getResultCode());
                    default -> {
                    }
                }
                loadMapper.updateById(load);
                if ("fail".equals(m.getResultCode()) && ("chem".equals(m.getMonitorKind()) || "pcd".equals(m.getMonitorKind()))) {
                    failWholeLoad(load, false);
                }
                if ("fail".equals(m.getResultCode()) && "bio".equals(m.getMonitorKind())) {
                    failWholeLoad(load, true);
                    createBioRecall(load, m);
                }
            }
        }
        return m;
    }

    @Transactional
    public CssdSterLoad review(String loadId) {
        LoginUser user = support.user();
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"finished".equals(load.getLoadStatus())) {
            throw new BizException("仅灭菌结束后可复核");
        }
        support.requireOrg(load.getOrgId());
        if ("reviewed".equals(load.getReviewStatus()) || load.getReviewedAt() != null) {
            throw new BizException("该锅次已复核");
        }
        OffsetDateTime now = support.now();
        LambdaUpdateWrapper<CssdSterLoad> uw = new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .eq(CssdSterLoad::getLoadStatus, "finished")
                .isNull(CssdSterLoad::getReviewedAt)
                .and(w -> w.isNull(CssdSterLoad::getReviewStatus).or().ne(CssdSterLoad::getReviewStatus, "reviewed"))
                .set(CssdSterLoad::getReviewStatus, "reviewed")
                .set(CssdSterLoad::getReviewedAt, now)
                .set(CssdSterLoad::getReviewStaffId, user.getStaffId())
                .set(CssdSterLoad::getReviewStaffNo, user.getStaffNo())
                .set(CssdSterLoad::getReviewStaffName, user.getStaffName());
        if (load.getStoreStatus() == null || load.getStoreStatus().isBlank()) {
            uw.set(CssdSterLoad::getStoreStatus, "pending");
            load.setStoreStatus("pending");
        }
        int updated = loadMapper.update(null, uw);
        if (updated != 1) {
            throw new BizException("该锅次已复核");
        }
        load.setReviewStatus("reviewed");
        load.setReviewedAt(now);
        load.setReviewStaffId(user.getStaffId());
        load.setReviewStaffNo(user.getStaffNo());
        load.setReviewStaffName(user.getStaffName());
        return load;
    }

    @Transactional
    public CssdSterLoad storeLoad(String loadId, String warehouseId) {
        LoginUser user = support.user();
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null) {
            throw new BizException("灭菌锅次不存在");
        }
        support.requireOrg(load.getOrgId());
        if (!"reviewed".equals(load.getReviewStatus()) && load.getReviewedAt() == null) {
            throw new BizException("须监测复核通过后入库");
        }
        if ("stored".equals(load.getStoreStatus()) || load.getStoredAt() != null) {
            throw new BizException("该锅次已入库");
        }
        if (warehouseId == null || warehouseId.isBlank()) {
            throw new BizException("请选择入库仓库");
        }
        CssdWarehouse warehouse = warehouseMapper.selectById(warehouseId);
        if (warehouse == null) {
            throw new BizException("仓库不存在");
        }
        support.requireOrg(warehouse.getOrgId());
        OffsetDateTime now = support.now();
        LambdaUpdateWrapper<CssdSterLoad> claim = new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .isNull(CssdSterLoad::getStoredAt)
                .and(w -> w.isNull(CssdSterLoad::getStoreStatus).or().ne(CssdSterLoad::getStoreStatus, "stored"))
                .set(CssdSterLoad::getStoreStatus, "stored")
                .set(CssdSterLoad::getStoredAt, now)
                .set(CssdSterLoad::getStoreStaffId, user.getStaffId())
                .set(CssdSterLoad::getStoreStaffNo, user.getStaffNo())
                .set(CssdSterLoad::getStoreStaffName, user.getStaffName())
                .set(CssdSterLoad::getWarehouseId, warehouse.getId())
                .set(CssdSterLoad::getWarehouseCode, warehouse.getWarehouseCode())
                .set(CssdSterLoad::getWarehouseName, warehouse.getWarehouseName());
        if (load.getCountStatus() == null || load.getCountStatus().isBlank()) {
            claim.set(CssdSterLoad::getCountStatus, "pending");
            load.setCountStatus("pending");
        }
        int claimed = loadMapper.update(null, claim);
        if (claimed != 1) {
            throw new BizException("该锅次已入库");
        }
        for (CssdSterLoadItem it : items(loadId)) {
            CssdPackInstance inst = instanceMapper.selectById(it.getInstanceId());
            if (inst == null) {
                throw new BizException("包不存在");
            }
            support.requireOrg(inst.getOrgId());
            if ("ster_failed".equals(inst.getStatus()) || isTest(inst.getPackCategory())) {
                continue;
            }
            String fromStatus = inst.getStatus();
            LambdaUpdateWrapper<CssdPackInstance> instUw = new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, fromStatus)
                    .set(CssdPackInstance::getSterLoadId, load.getId())
                    .set(CssdPackInstance::getSterLoadNo, load.getLoadNo())
                    .set(CssdPackInstance::getDeviceId, load.getDeviceId())
                    .set(CssdPackInstance::getDeviceCode, load.getDeviceCode())
                    .set(CssdPackInstance::getDeviceName, load.getDeviceName())
                    .set(CssdPackInstance::getDeviceNo, load.getDeviceNo())
                    .set(CssdPackInstance::getWarehouseId, warehouse.getId())
                    .set(CssdPackInstance::getWarehouseCode, warehouse.getWarehouseCode())
                    .set(CssdPackInstance::getWarehouseName, warehouse.getWarehouseName());
            if (Integer.valueOf(0).equals(inst.getNeedStore())) {
                instUw.set(CssdPackInstance::getStatus, "released")
                        .set(CssdPackInstance::getReleasedAt, now)
                        .set(CssdPackInstance::getReleaseStaffId, user.getStaffId())
                        .set(CssdPackInstance::getReleaseStaffNo, user.getStaffNo())
                        .set(CssdPackInstance::getReleaseStaffName, user.getStaffName());
            } else {
                instUw.set(CssdPackInstance::getStatus, "stored")
                        .set(CssdPackInstance::getStoredAt, now)
                        .set(CssdPackInstance::getStoreStaffId, user.getStaffId())
                        .set(CssdPackInstance::getStoreStaffNo, user.getStaffNo())
                        .set(CssdPackInstance::getStoreStaffName, user.getStaffName());
            }
            int instUpdated = instanceMapper.update(null, instUw);
            if (instUpdated != 1) {
                throw new BizException("包状态已变化，不能入库: " + inst.getBarcode());
            }
        }
        load.setStoreStatus("stored");
        load.setStoredAt(now);
        load.setStoreStaffId(user.getStaffId());
        load.setStoreStaffNo(user.getStaffNo());
        load.setStoreStaffName(user.getStaffName());
        load.setWarehouseId(warehouse.getId());
        load.setWarehouseCode(warehouse.getWarehouseCode());
        load.setWarehouseName(warehouse.getWarehouseName());
        return load;
    }

    @Transactional
    public CssdSterLoad countLoad(String loadId) {
        LoginUser user = support.user();
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null) {
            throw new BizException("灭菌锅次不存在");
        }
        support.requireOrg(load.getOrgId());
        if (!"stored".equals(load.getStoreStatus()) && load.getStoredAt() == null) {
            throw new BizException("须复核入库后盘点");
        }
        if ("counted".equals(load.getCountStatus()) || load.getCountedAt() != null) {
            throw new BizException("该锅次已盘点");
        }
        OffsetDateTime now = support.now();
        int updated = loadMapper.update(null, new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .isNull(CssdSterLoad::getCountedAt)
                .and(w -> w.isNull(CssdSterLoad::getCountStatus).or().ne(CssdSterLoad::getCountStatus, "counted"))
                .set(CssdSterLoad::getCountStatus, "counted")
                .set(CssdSterLoad::getCountedAt, now)
                .set(CssdSterLoad::getCountStaffId, user.getStaffId())
                .set(CssdSterLoad::getCountStaffNo, user.getStaffNo())
                .set(CssdSterLoad::getCountStaffName, user.getStaffName()));
        if (updated != 1) {
            throw new BizException("该锅次已盘点");
        }
        load.setCountStatus("counted");
        load.setCountedAt(now);
        load.setCountStaffId(user.getStaffId());
        load.setCountStaffNo(user.getStaffNo());
        load.setCountStaffName(user.getStaffName());
        return load;
    }

    @Transactional
    public CssdSterLoad release(String loadId) {
        LoginUser user = support.user();
        CssdSterLoad load = loadMapper.selectById(loadId);
        if (load == null || !"finished".equals(load.getLoadStatus())) {
            throw new BizException("须灭菌结束后放行");
        }
        if (clinicalLoad(load) && "high".equals(load.getSterTempClass()) && !bdPassToday(load.getDeviceId())) {
            throw new BizException("高温当日BD未合格，不得放行");
        }
        if (!"pass".equals(load.getPcdResult())) {
            throw new BizException("本锅PCD未合格，不得放行");
        }
        if (!"pass".equals(load.getChemResult())) {
            throw new BizException("本锅化学监测未合格，不得放行");
        }
        if (configs.waitBio() && !"pass".equals(load.getBioResult())) {
            throw new BizException("生物监测未合格，不得放行");
        }
        if ("released".equals(load.getReleaseStatus()) || load.getReleasedAt() != null) {
            throw new BizException("该锅次已放行");
        }
        support.requireOrg(load.getOrgId());
        OffsetDateTime now = support.now();
        int claimed = loadMapper.update(null, new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .eq(CssdSterLoad::getLoadStatus, "finished")
                .isNull(CssdSterLoad::getReleasedAt)
                .and(w -> w.isNull(CssdSterLoad::getReleaseStatus).or().ne(CssdSterLoad::getReleaseStatus, "released"))
                .set(CssdSterLoad::getReleaseStatus, "released")
                .set(CssdSterLoad::getReleasedAt, now));
        if (claimed != 1) {
            throw new BizException("该锅次已放行");
        }
        load.setReleaseStatus("released");
        load.setReleasedAt(now);
        for (CssdSterLoadItem it : items(loadId)) {
            CssdPackInstance inst = instanceMapper.selectById(it.getInstanceId());
            if (inst == null) {
                throw new BizException("包不存在");
            }
            if ("ster_failed".equals(inst.getStatus()) || isTest(inst.getPackCategory())) {
                continue;
            }
            int instUpdated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, inst.getStatus())
                    .set(CssdPackInstance::getStatus, "released")
                    .set(CssdPackInstance::getReleasedAt, now)
                    .set(CssdPackInstance::getReleaseStaffId, user.getStaffId())
                    .set(CssdPackInstance::getReleaseStaffNo, user.getStaffNo())
                    .set(CssdPackInstance::getReleaseStaffName, user.getStaffName()));
            if (instUpdated != 1) {
                throw new BizException("包状态已变化，不能放行: " + inst.getBarcode());
            }
        }
        return load;
    }

    @Transactional
    public CssdPackInstance store(String barcode) {
        return store(barcode, null);
    }

    @Transactional
    public CssdPackInstance store(String barcode, String warehouseId) {
        LoginUser user = support.user();
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode));
        if (inst == null) {
            throw new BizException("包不存在");
        }
        support.requireOrg(inst.getOrgId());
        if ("ster_done".equals(inst.getStatus())) {
            CssdSterLoad load = inst.getSterLoadId() == null ? null : loadMapper.selectById(inst.getSterLoadId());
            boolean reviewed = load != null && ("reviewed".equals(load.getReviewStatus()) || load.getReviewedAt() != null);
            if (!reviewed) {
                List<CssdSterLoadItem> loadItems = loadItemMapper.selectList(new LambdaQueryWrapper<CssdSterLoadItem>()
                        .eq(CssdSterLoadItem::getInstanceId, inst.getId()));
                for (CssdSterLoadItem item : loadItems) {
                    CssdSterLoad hit = loadMapper.selectById(item.getLoadId());
                    if (hit != null && ("reviewed".equals(hit.getReviewStatus()) || hit.getReviewedAt() != null)) {
                        reviewed = true;
                        break;
                    }
                }
            }
            if (!reviewed) {
                throw new BizException("须监测复核通过后入库");
            }
        } else {
            support.requireStatus(inst, "released");
        }
        if (!Integer.valueOf(1).equals(inst.getNeedStore())) {
            throw new BizException("该包不需入库");
        }
        CssdWarehouse warehouse = resolveStoreWarehouse(inst, warehouseId);
        OffsetDateTime now = support.now();
        String fromStatus = inst.getStatus();
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, fromStatus)
                .set(CssdPackInstance::getStatus, "stored")
                .set(CssdPackInstance::getStoredAt, now)
                .set(CssdPackInstance::getStoreStaffId, user.getStaffId())
                .set(CssdPackInstance::getStoreStaffNo, user.getStaffNo())
                .set(CssdPackInstance::getStoreStaffName, user.getStaffName())
                .set(CssdPackInstance::getWarehouseId, warehouse.getId())
                .set(CssdPackInstance::getWarehouseCode, warehouse.getWarehouseCode())
                .set(CssdPackInstance::getWarehouseName, warehouse.getWarehouseName()));
        if (updated != 1) {
            throw new BizException("包状态已变化，不能入库: " + inst.getBarcode());
        }
        inst.setStatus("stored");
        inst.setStoredAt(now);
        inst.setStoreStaffId(user.getStaffId());
        inst.setStoreStaffNo(user.getStaffNo());
        inst.setStoreStaffName(user.getStaffName());
        inst.setWarehouseId(warehouse.getId());
        inst.setWarehouseCode(warehouse.getWarehouseCode());
        inst.setWarehouseName(warehouse.getWarehouseName());
        return inst;
    }

    private CssdWarehouse resolveStoreWarehouse(CssdPackInstance inst, String warehouseId) {
        String id = warehouseId;
        if (id == null || id.isBlank()) {
            id = inst.getWarehouseId();
        }
        CssdWarehouse warehouse = null;
        if (id != null && !id.isBlank()) {
            warehouse = warehouseMapper.selectById(id);
        }
        if (warehouse == null && inst.getOrgId() != null && !inst.getOrgId().isBlank()) {
            warehouse = warehouseMapper.selectOne(new LambdaQueryWrapper<CssdWarehouse>()
                    .eq(CssdWarehouse::getOrgId, inst.getOrgId())
                    .last("LIMIT 1"));
        }
        if (warehouse == null) {
            throw new BizException("请选择入库仓库");
        }
        support.requireOrg(warehouse.getOrgId());
        return warehouse;
    }

    @Transactional
    public CssdPackInstance isolate(String id, boolean isolate) {
        LoginUser user = support.user();
        CssdPackInstance inst = instanceMapper.selectById(id);
        if (inst == null) {
            throw new BizException("包不存在");
        }
        support.requireOrg(inst.getOrgId());
        String status = inst.getStatus() == null ? "" : inst.getStatus();
        boolean inStock = "stored".equals(status) || "released".equals(status);
        if (!inStock) {
            throw new BizException("仅在库包可隔离");
        }
        if (isolate) {
            OffsetDateTime now = support.now();
            int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .in(CssdPackInstance::getStatus, "stored", "released")
                    .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                    .set(CssdPackInstance::getIsolateFlag, 1)
                    .set(CssdPackInstance::getIsolateAt, now)
                    .set(CssdPackInstance::getIsolateStaffId, user.getStaffId())
                    .set(CssdPackInstance::getIsolateStaffNo, user.getStaffNo())
                    .set(CssdPackInstance::getIsolateStaffName, user.getStaffName()));
            if (updated != 1) {
                throw new BizException("该包已隔离或状态已变化");
            }
            inst.setIsolateFlag(1);
            inst.setIsolateAt(now);
            inst.setIsolateStaffId(user.getStaffId());
            inst.setIsolateStaffNo(user.getStaffNo());
            inst.setIsolateStaffName(user.getStaffName());
        } else {
            instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .set(CssdPackInstance::getIsolateFlag, 0)
                    .set(CssdPackInstance::getIsolateAt, null)
                    .set(CssdPackInstance::getIsolateStaffId, null)
                    .set(CssdPackInstance::getIsolateStaffNo, null)
                    .set(CssdPackInstance::getIsolateStaffName, null));
            inst.setIsolateFlag(0);
            inst.setIsolateAt(null);
            inst.setIsolateStaffId(null);
            inst.setIsolateStaffNo(null);
            inst.setIsolateStaffName(null);
        }
        return inst;
    }

    public CssdRecall createBioRecall(CssdSterLoad load, CssdMonitor monitor) {
        LoginUser user = support.user();
        LocalDate since = lastBioPassDate(load.getDeviceId(), monitor.getMonitorDate());
        CssdRecall recall = new CssdRecall();
        recall.setId(support.id());
        String recallOrgId = support.writeOrgId(load.getOrgId());
        recall.setOrgId(recallOrgId);
        recall.setOrgCode(support.orgCodeOf(recallOrgId));
        recall.setRecallNo(support.billNo("ZH"));
        recall.setRecallName("生物监测不合格召回");
        recall.setRecallStatus("processing");
        recall.setRecallReason("bio_fail");
        recall.setRecallType("bio_fail");
        recall.setRiskLevel("high");
        recall.setBatchNo(load.getLoadNo());
        recall.setDutyDeptName("供应中心");
        recall.setDeviceId(load.getDeviceId());
        recall.setDeviceCode(load.getDeviceCode());
        recall.setDeviceName(load.getDeviceName());
        recall.setDeviceNo(load.getDeviceNo());
        recall.setLoadId(load.getId());
        recall.setLoadNo(load.getLoadNo());
        recall.setMonitorId(monitor.getId());
        recall.setSinceTime(since.atStartOfDay().atOffset(support.now().getOffset()));
        recall.setOperatorId(user.getStaffId());
        recall.setOperatorNo(user.getStaffNo());
        recall.setOperatorName(user.getStaffName());
        recall.setRecalledAt(support.now());
        recall.setOccurAt(support.now());
        recall.setNotifyMethod("站内消息 + 短信");
        recall.setFinalHandle("待评估后重处理或报废");
        recall.setPackQty(0);
        recallMapper.insert(recall);
        List<CssdPackInstance> scope = instanceMapper.selectList(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getDeviceId, load.getDeviceId())
                .ge(CssdPackInstance::getSterilizeDate, since)
                .in(CssdPackInstance::getStatus, List.of("released", "stored", "distributed", "received",
                        "pre_checked", "used")));
        int line = 1;
        for (CssdPackInstance inst : scope) {
            CssdRecallItem ri = new CssdRecallItem();
            ri.setId(support.id());
            ri.setRecallId(recall.getId());
            ri.setRecallNo(recall.getRecallNo());
            ri.setLineNo(line++);
            ri.setInstanceId(inst.getId());
            ri.setBarcode(inst.getBarcode());
            ri.setTemplateId(inst.getTemplateId());
            ri.setTemplateCode(inst.getTemplateCode());
            ri.setTemplateName(inst.getTemplateName());
            ri.setLocDeptId(inst.getLocDeptId());
            ri.setLocDeptCode(inst.getLocDeptCode());
            ri.setLocDeptName(inst.getLocDeptName());
            ri.setLocCampusId(inst.getLocCampusId());
            ri.setLocCampusCode(inst.getLocCampusCode());
            ri.setLocCampusName(inst.getLocCampusName());
            boolean used = "used".equals(inst.getStatus()) || "pre_checked".equals(inst.getStatus());
            ri.setUsedFlag(used ? 1 : 0);
            ri.setPatientNo(inst.getPatientNo());
            ri.setPatientName(inst.getPatientName());
            ri.setBedNo(inst.getBedNo());
            ri.setSurgeonId(inst.getSurgeonId());
            ri.setSurgeonNo(inst.getSurgeonNo());
            ri.setSurgeonName(inst.getSurgeonName());
            recallService.snapshotItem(recall, ri, inst, true);
            recallItemMapper.insert(ri);
            recallService.isolatePack(inst);
        }
        recall.setPackQty(Math.max(0, line - 1));
        recallMapper.updateById(recall);
        recallService.addLog(recall, "供应中心", "发起召回");
        return recall;
    }

    @Transactional
    public CssdPackInstance confirmReturn(String barcode) {
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode));
        if (inst == null || !"recalled".equals(inst.getStatus())) {
            throw new BizException("非召回包");
        }
        return inst;
    }

    private void failWholeLoad(CssdSterLoad load, boolean bio) {
        loadMapper.update(null, new LambdaUpdateWrapper<CssdSterLoad>()
                .eq(CssdSterLoad::getId, load.getId())
                .set(CssdSterLoad::getReleaseStatus, "rejected"));
        load.setReleaseStatus("rejected");
        for (CssdSterLoadItem it : items(load.getId())) {
            CssdPackInstance inst = instanceMapper.selectById(it.getInstanceId());
            if (inst == null || isTest(inst.getPackCategory()) || "ster_failed".equals(inst.getStatus())) {
                continue;
            }
            int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, inst.getStatus())
                    .set(CssdPackInstance::getStatus, "ster_failed"));
            if (updated != 1) {
                throw new BizException("包状态已变化，不能整锅失败: " + inst.getBarcode());
            }
        }
    }

    private boolean clinicalLoad(CssdSterLoad load) {
        return items(load.getId()).stream().anyMatch(it -> !isTest(it.getPackCategory()));
    }

    private boolean isTest(String cat) {
        return cat != null && cat.startsWith("test_");
    }

    private boolean bdPassToday(String deviceId) {
        return monitorMapper.selectCount(new LambdaQueryWrapper<CssdMonitor>()
                .eq(CssdMonitor::getDeviceId, deviceId)
                .eq(CssdMonitor::getMonitorKind, "bd")
                .eq(CssdMonitor::getResultCode, "pass")
                .eq(CssdMonitor::getMonitorDate, LocalDate.now())) > 0;
    }

    private boolean deviceBlocked(String deviceId) {
        CssdMonitor lastBio = monitorMapper.selectOne(new LambdaQueryWrapper<CssdMonitor>()
                .eq(CssdMonitor::getDeviceId, deviceId)
                .eq(CssdMonitor::getMonitorKind, "bio")
                .in(CssdMonitor::getResultCode, List.of("pass", "fail"))
                .orderByDesc(CssdMonitor::getResultAt)
                .last("limit 1"));
        return lastBio != null && "fail".equals(lastBio.getResultCode());
    }

    private LocalDate lastBioPassDate(String deviceId, LocalDate failDate) {
        CssdMonitor last = monitorMapper.selectOne(new LambdaQueryWrapper<CssdMonitor>()
                .eq(CssdMonitor::getDeviceId, deviceId)
                .eq(CssdMonitor::getMonitorKind, "bio")
                .eq(CssdMonitor::getResultCode, "pass")
                .lt(CssdMonitor::getMonitorDate, failDate)
                .orderByDesc(CssdMonitor::getMonitorDate)
                .last("limit 1"));
        return last == null ? LocalDate.of(1970, 1, 1) : last.getMonitorDate();
    }

    private List<CssdSterLoadItem> items(String loadId) {
        return loadItemMapper.selectList(new LambdaQueryWrapper<CssdSterLoadItem>().eq(CssdSterLoadItem::getLoadId, loadId));
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static LocalDate parseDate(Object o) {
        String s = str(o);
        if (s == null || s.isBlank()) {
            return null;
        }
        return LocalDate.parse(s.trim().substring(0, 10));
    }

    private void applyLoadMonitors(CssdSterLoad load, Map<String, Object> body) {
        if (body.containsKey("pcdResult")) {
            load.setPcdResult(normResult(body.get("pcdResult")));
        }
        if (body.containsKey("chemResult")) {
            load.setChemResult(normResult(body.get("chemResult")));
        }
        if (body.containsKey("bioResult")) {
            load.setBioResult(normResult(body.get("bioResult")));
        }
        if ("fail".equals(normResult(body.get("bioRecall")))) {
            load.setBioResult("fail");
        }
    }

    private static String normResult(Object raw) {
        String s = str(raw);
        if (s == null || s.isBlank()) {
            return "pass";
        }
        s = s.trim().toLowerCase();
        if ("fail".equals(s) || "不合格".equals(s) || "1".equals(s) || "yes".equals(s)) {
            return "fail";
        }
        return "pass";
    }

    private void applyLoadDates(CssdSterLoad load, Map<String, Object> body) {
        LocalDate startDate = parseDate(body.get("startDate"));
        LocalDate endDate = parseDate(body.get("endDate"));
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BizException("装载开始日期不能晚于装载结束日期");
        }
        if (startDate != null) {
            load.setStartedAt(keepOrApplyDateTime(load.getStartedAt(), startDate));
        }
        if (body.containsKey("endDate")) {
            load.setLoadedAt(endDate == null ? null : keepOrApplyDateTime(load.getLoadedAt(), endDate));
        }
    }

    private OffsetDateTime keepOrApplyDateTime(OffsetDateTime current, LocalDate date) {
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        if (current != null && current.atZoneSameInstant(zone).toLocalDate().equals(date)
                && !current.atZoneSameInstant(zone).toLocalTime().equals(java.time.LocalTime.MIDNIGHT)) {
            return current;
        }
        return date.atTime(support.now().atZoneSameInstant(zone).toLocalTime()).atZone(zone).toOffsetDateTime();
    }

    @SuppressWarnings("unchecked")
    private void syncItems(String loadId, Object rawBarcodes) {
        if (!(rawBarcodes instanceof List<?> list)) {
            return;
        }
        List<String> barcodes = list.stream()
                .map(SterMonitorService::str)
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .toList();
        List<CssdSterLoadItem> current = items(loadId);
        for (CssdSterLoadItem item : current) {
            if (!barcodes.contains(item.getBarcode())) {
                removeItem(loadId, item.getId());
            }
        }
        List<String> existing = items(loadId).stream().map(CssdSterLoadItem::getBarcode).toList();
        for (String barcode : barcodes) {
            if (!existing.contains(barcode)) {
                addItem(loadId, barcode);
            }
        }
    }
}
