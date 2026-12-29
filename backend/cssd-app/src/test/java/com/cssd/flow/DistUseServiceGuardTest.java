package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.his.HisAdapter;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdApplyItem;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdDistItem;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdApplyItemMapper;
import com.cssd.infra.mapper.CssdCartMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdDistItemMapper;
import com.cssd.infra.mapper.CssdHisSyncLogMapper;
import com.cssd.infra.mapper.CssdOnceLotMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.LoginUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DistUseServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdApplyBillMapper applyBillMapper;
    @Mock private CssdApplyItemMapper applyItemMapper;
    @Mock private CssdDistBillMapper distBillMapper;
    @Mock private CssdDistItemMapper distItemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdPackTemplateMapper templateMapper;
    @Mock private CssdWarehouseMapper warehouseMapper;
    @Mock private CssdCartMapper cartMapper;
    @Mock private CssdUseCheckMapper useCheckMapper;
    @Mock private CssdUseCheckItemMapper useCheckItemMapper;
    @Mock private CssdStaffMapper staffMapper;
    @Mock private CssdHisSyncLogMapper hisLogMapper;
    @Mock private CssdOnceLotMapper onceLotMapper;
    @Mock private HisAdapter hisAdapter;

    private DistUseService service;
    private LoginUser user;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdApplyItem.class, CssdPackInstance.class, CssdDistBill.class, CssdApplyBill.class,
                CssdUseCheck.class, CssdUseCheckItem.class);
    }

    @BeforeEach
    void setUp() {
        service = new DistUseService(support, applyBillMapper, applyItemMapper, distBillMapper, distItemMapper,
                instanceMapper, templateMapper, warehouseMapper, cartMapper, useCheckMapper, useCheckItemMapper,
                staffMapper, hisLogMapper, onceLotMapper, hisAdapter);
        user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
        user.setRole("admin");
    }

    @Test
    void issueRejectsIsolatedPackOnNonWarehousePath() {
        stubIssueBill();
        CssdPackInstance inst = storedPack();
        inst.setIsolateFlag(1);
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.issue(issueBody(false)));
        assertEquals("隔离包不得发放", ex.getMessage());
        verify(applyItemMapper, never()).update(any(), any());
    }

    @Test
    void warehouseIssueRejectsPackWithoutLegalLabel() {
        stubIssueBill();
        CssdPackInstance inst = storedPack();
        inst.setLegalPrintedAt(null);
        inst.setWarehouseId("wh-1");
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.issue(issueBody(true)));
        assertEquals("未打法规签不得发放: PK-001", ex.getMessage());
        verify(applyItemMapper, never()).update(any(), any());
    }

    @Test
    void issueRejectsUnreleasedStoredPack() {
        stubIssueBill();
        CssdPackInstance inst = storedPack();
        inst.setStatus("released");
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> service.issue(issueBody(false)));
        assertEquals("常规包须先入库再发放", ex.getMessage());
    }

    @Test
    void issueRejectsWhenDistQtyConditionMisses() {
        stubIssueBill();
        CssdPackInstance inst = storedPack();
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);
        CssdApplyItem item = applyItem(0, 1);
        when(applyItemMapper.selectOne(any())).thenReturn(item);
        when(support.id()).thenReturn("di-1");
        when(applyItemMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.issue(issueBody(false)));
        assertEquals("可少发不可多发: 手术包", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void issueRejectsWhenInstanceStatusConditionMisses() {
        stubIssueBill();
        CssdPackInstance inst = storedPack();
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);
        when(applyItemMapper.selectOne(any())).thenReturn(applyItem(0, 1));
        when(support.id()).thenReturn("di-1");
        when(applyItemMapper.update(any(), any())).thenReturn(1);
        when(instanceMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.issue(issueBody(false)));
        assertEquals("当前状态不得发放: PK-001", ex.getMessage());
    }

    @Test
    void receiveRejectsAlreadyReceivedBill() {
        when(support.user()).thenReturn(user);
        CssdDistBill dist = new CssdDistBill();
        dist.setId("dist-1");
        dist.setOrgId("org-1");
        dist.setReceivedAt(OffsetDateTime.now());
        when(distBillMapper.selectById("dist-1")).thenReturn(dist);

        BizException ex = assertThrows(BizException.class, () -> service.receive("dist-1"));
        assertEquals("该发放单已签收", ex.getMessage());
        verify(distBillMapper, never()).update(any(), any());
    }

    @Test
    void receiveRejectsWhenBillClaimMisses() {
        when(support.user()).thenReturn(user);
        when(support.now()).thenReturn(OffsetDateTime.now());
        CssdDistBill dist = new CssdDistBill();
        dist.setId("dist-1");
        dist.setOrgId("org-1");
        when(distBillMapper.selectById("dist-1")).thenReturn(dist);
        when(distBillMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.receive("dist-1"));
        assertEquals("该发放单已签收", ex.getMessage());
    }

    @Test
    void receiveDeptPacksRejectsAlreadyReceivedPack() {
        when(support.user()).thenReturn(user);
        CssdPackInstance inst = storedPack();
        inst.setStatus("received");
        inst.setLocDeptId("dept-1");
        when(instanceMapper.selectById("inst-1")).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.receiveDeptPacks(List.of("inst-1")));
        assertEquals("仅已发放待签收的包可签收确认: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void returnUnusedRejectsIsolatedPack() {
        CssdPackInstance inst = storedPack();
        inst.setStatus("received");
        inst.setIsolateFlag(1);
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> service.returnUnused("PK-001"));
        assertEquals("隔离包不得退无菌库: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void preCheckRejectsIsolatedPack() {
        when(support.user()).thenReturn(user);
        when(support.writeOrgId(any())).thenReturn("org-1");
        when(support.orgCodeOf("org-1")).thenReturn("ORG");
        when(support.billNo("HZ")).thenReturn("HZ-1");
        when(support.id()).thenReturn("chk-1", "item-1");
        when(support.now()).thenReturn(OffsetDateTime.now());
        CssdPackInstance inst = storedPack();
        inst.setStatus("received");
        inst.setIsolateFlag(1);
        inst.setReleasedAt(OffsetDateTime.now());
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> service.preCheck(Map.of(
                "barcodes", List.of("PK-001"),
                "patientNo", "ZY1",
                "patientName", "患者"
        )));
        assertEquals("隔离包不得术前使用: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void postCheckRejectsIsolatedPack() {
        when(support.user()).thenReturn(user);
        when(support.writeOrgId(any())).thenReturn("org-1");
        when(support.orgCodeOf("org-1")).thenReturn("ORG");
        when(support.billNo("HZ")).thenReturn("HZ-1");
        when(support.id()).thenReturn("chk-1", "item-1");
        when(support.now()).thenReturn(OffsetDateTime.now());
        CssdPackInstance inst = storedPack();
        inst.setStatus("pre_checked");
        inst.setIsolateFlag(1);
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.postCheck(Map.of(
                "barcodes", List.of("PK-001")
        )));
        assertEquals("隔离包不得术后使用: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void submitDraftApplyRejectsWhenDraftConditionMisses() {
        when(support.user()).thenReturn(user);
        when(support.now()).thenReturn(OffsetDateTime.now());
        CssdApplyBill bill = new CssdApplyBill();
        bill.setId("apply-1");
        bill.setOrgId("org-1");
        bill.setBillStatus("draft");
        when(applyBillMapper.selectById("apply-1")).thenReturn(bill);
        CssdApplyItem item = applyItem(0, 1);
        when(applyItemMapper.selectList(any())).thenReturn(List.of(item));
        when(applyBillMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.submitDraftApply("apply-1"));
        assertEquals("仅未提交单据可提交", ex.getMessage());
    }

    @Test
    void confirmUseRegRejectsExpiredPack() {
        CssdApplyBill apply = new CssdApplyBill();
        apply.setId("apply-1");
        apply.setOrgId("org-1");
        when(applyBillMapper.selectById("apply-1")).thenReturn(apply);
        CssdUseCheck chk = new CssdUseCheck();
        chk.setId("chk-1");
        chk.setOrgId("org-1");
        chk.setCheckStatus("draft");
        when(useCheckMapper.selectOne(any())).thenReturn(chk);
        CssdUseCheckItem item = new CssdUseCheckItem();
        item.setCheckId("chk-1");
        item.setInstanceId("inst-1");
        when(useCheckItemMapper.selectList(any())).thenReturn(List.of(item));
        when(support.user()).thenReturn(user);
        when(support.now()).thenReturn(OffsetDateTime.now());
        when(useCheckMapper.update(any(), any())).thenReturn(1);
        CssdPackInstance inst = storedPack();
        inst.setStatus("received");
        when(instanceMapper.selectById("inst-1")).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> service.confirmUseReg("apply-1", Map.of()));
        assertEquals("过期包不得确认使用: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void confirmUseRegRejectsIsolatedPack() {
        CssdApplyBill apply = new CssdApplyBill();
        apply.setId("apply-1");
        apply.setOrgId("org-1");
        when(applyBillMapper.selectById("apply-1")).thenReturn(apply);
        CssdUseCheck chk = new CssdUseCheck();
        chk.setId("chk-1");
        chk.setOrgId("org-1");
        chk.setCheckStatus("draft");
        when(useCheckMapper.selectOne(any())).thenReturn(chk);
        CssdUseCheckItem item = new CssdUseCheckItem();
        item.setCheckId("chk-1");
        item.setInstanceId("inst-1");
        when(useCheckItemMapper.selectList(any())).thenReturn(List.of(item));
        when(support.user()).thenReturn(user);
        when(support.now()).thenReturn(OffsetDateTime.now());
        when(useCheckMapper.update(any(), any())).thenReturn(1);
        CssdPackInstance inst = storedPack();
        inst.setStatus("received");
        inst.setIsolateFlag(1);
        when(instanceMapper.selectById("inst-1")).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> service.confirmUseReg("apply-1", Map.of()));
        assertEquals("隔离包不得确认使用: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    private void stubIssueBill() {
        when(support.user()).thenReturn(user);
        when(support.writeOrgId("org-1")).thenReturn("org-1");
        when(support.orgCodeOf("org-1")).thenReturn("ORG");
        when(support.billNo("FF")).thenReturn("FF-1");
        when(support.id()).thenReturn("dist-1");
        CssdApplyBill apply = new CssdApplyBill();
        apply.setId("apply-1");
        apply.setOrgId("org-1");
        apply.setBillNo("SL-1");
        apply.setBillStatus("submitted");
        apply.setDeptId("dept-1");
        apply.setDeptCode("D1");
        apply.setDeptName("手术室");
        apply.setWarehouseId("wh-1");
        when(applyBillMapper.selectById("apply-1")).thenReturn(apply);
    }

    private Map<String, Object> issueBody(boolean warehouseIssue) {
        return Map.of(
                "applyBillId", "apply-1",
                "barcodes", List.of("PK-001"),
                "distMode", "cart",
                "warehouseIssue", warehouseIssue
        );
    }

    private CssdPackInstance storedPack() {
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setOrgId("org-1");
        inst.setBarcode("PK-001");
        inst.setTemplateId("tpl-1");
        inst.setTemplateName("手术包");
        inst.setStatus("stored");
        inst.setNeedStore(1);
        inst.setIsolateFlag(0);
        inst.setLegalPrintedAt(OffsetDateTime.now());
        inst.setWarehouseId("wh-1");
        inst.setPackCategory("surgical");
        return inst;
    }

    private CssdApplyItem applyItem(int distQty, int qty) {
        CssdApplyItem item = new CssdApplyItem();
        item.setId("item-1");
        item.setTemplateId("tpl-1");
        item.setTemplateName("手术包");
        item.setDistQty(distQty);
        item.setQty(qty);
        return item;
    }
}
