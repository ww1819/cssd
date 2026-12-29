package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackReturnBill;
import com.cssd.infra.entity.CssdPackReturnItem;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackReturnBillMapper;
import com.cssd.infra.mapper.CssdPackReturnItemMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.LoginUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PackReturnServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdPackReturnBillMapper billMapper;
    @Mock private CssdPackReturnItemMapper itemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdWarehouseMapper warehouseMapper;
    @Mock private CssdReturnBillMapper returnBillMapper;
    @Mock private CssdReturnItemMapper returnItemMapper;
    @Mock private CssdRecycleBillMapper recycleBillMapper;
    @Mock private CssdRecycleItemMapper recycleItemMapper;

    private PackReturnService service;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdPackInstance.class, CssdPackReturnBill.class, CssdPackReturnItem.class,
                CssdReturnBill.class);
    }

    @BeforeEach
    void setUp() {
        service = new PackReturnService(support, billMapper, itemMapper, instanceMapper, warehouseMapper,
                returnBillMapper, returnItemMapper, recycleBillMapper, recycleItemMapper);
    }

    @Test
    void previewRejectsRecalledPack() {
        CssdPackInstance inst = pack("PK-R", "recalled");
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.preview("PK-R", "dept-1"));
        assertEquals("召回包须走召回收回，不能退包登记: PK-R", ex.getMessage());
    }

    @Test
    void previewMarksReceivedUnopenedAsSterile() {
        CssdPackInstance inst = pack("PK-S", "received");
        inst.setLocDeptId("dept-1");
        inst.setExpireDate(LocalDate.now().plusDays(3));
        inst.setIsolateFlag(0);
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);
        when(returnBillMapper.selectList(any())).thenReturn(List.of());
        when(billMapper.selectList(any())).thenReturn(List.of());

        Map<String, Object> row = service.preview("PK-S", "dept-1");
        assertEquals("sterile", row.get("destKind"));
    }

    @Test
    void previewMarksUsedPackAsRecycle() {
        CssdPackInstance inst = pack("PK-U", "used");
        inst.setLocDeptId("dept-1");
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);
        when(returnBillMapper.selectList(any())).thenReturn(List.of());
        when(billMapper.selectList(any())).thenReturn(List.of());

        Map<String, Object> row = service.preview("PK-U", "dept-1");
        assertEquals("recycle", row.get("destKind"));
    }

    @Test
    void previewRejectsOtherDeptPack() {
        CssdPackInstance inst = pack("PK-D", "received");
        inst.setLocDeptId("dept-2");
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.preview("PK-D", "dept-1"));
        assertEquals("只能登记当前科室的退回包: PK-D", ex.getMessage());
    }

    @Test
    void submitRejectsClosedBill() {
        CssdPackReturnBill bill = new CssdPackReturnBill();
        bill.setId("tb-1");
        bill.setOrgId("org-1");
        bill.setBillStatus("closed");
        when(billMapper.selectById("tb-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.submit("tb-1"));
        assertEquals("仅未提交退包单可修改或删除", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void saveRejectsSterileWithoutWarehouse() {
        LoginUser user = new LoginUser();
        user.setOrgId("org-1");
        when(support.user()).thenReturn(user);
        when(support.writeOrgId("org-1")).thenReturn("org-1");
        when(support.orgCodeOf("org-1")).thenReturn("ORG");
        when(support.id()).thenReturn("id-1", "id-2");
        when(support.billNo("TB")).thenReturn("TB202612290001");
        CssdDept dept = new CssdDept();
        dept.setId("dept-1");
        dept.setDeptCode("D1");
        dept.setDeptName("手术室");
        when(support.dept("dept-1")).thenReturn(dept);
        CssdPackInstance inst = pack("PK-S", "received");
        inst.setLocDeptId("dept-1");
        inst.setExpireDate(LocalDate.now().plusDays(2));
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(support.isExpired(inst)).thenReturn(false);
        when(returnBillMapper.selectList(any())).thenReturn(List.of());
        when(billMapper.selectList(any())).thenReturn(List.of());

        BizException ex = assertThrows(BizException.class, () -> service.save(Map.of(
                "deptId", "dept-1",
                "items", List.of(Map.of("barcode", "PK-S"))
        )));
        assertEquals("退回无菌侧须选择仓库", ex.getMessage());
        verify(billMapper, never()).insert(any(CssdPackReturnBill.class));
    }

    private CssdPackInstance pack(String barcode, String status) {
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-" + barcode);
        inst.setOrgId("org-1");
        inst.setBarcode(barcode);
        inst.setStatus(status);
        inst.setTemplateCode("T1");
        inst.setTemplateName("剖腹包");
        return inst;
    }
}
