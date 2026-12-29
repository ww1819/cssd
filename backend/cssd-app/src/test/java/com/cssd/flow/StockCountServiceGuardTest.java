package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdStaff;
import com.cssd.infra.entity.CssdStockCountBill;
import com.cssd.infra.entity.CssdStockCountItem;

import com.cssd.infra.mapper.CssdInstrumentMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateItemMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdStockCountBillMapper;
import com.cssd.infra.mapper.CssdStockCountItemMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.LoginUser;
import com.cssd.security.OrgScope;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockCountServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdStockCountBillMapper billMapper;
    @Mock private CssdStockCountItemMapper itemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdStaffMapper staffMapper;
    @Mock private CssdWarehouseMapper warehouseMapper;
    @Mock private CssdPackTemplateItemMapper templateItemMapper;
    @Mock private CssdInstrumentMapper instrumentMapper;
    @Mock private OrgScope orgScope;

    private StockCountService service;
    private LoginUser user;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdStockCountBill.class, CssdPackInstance.class, CssdStockCountItem.class);
    }

    @BeforeEach
    void setUp() {
        service = new StockCountService(support, billMapper, itemMapper, instanceMapper, staffMapper,
                warehouseMapper, templateItemMapper, instrumentMapper, orgScope);
        user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
    }

    @Test
    void submitRejectsAlreadyCountedBill() {
        CssdStockCountBill bill = draftBill();
        bill.setBillStatus("counted");
        when(billMapper.selectById("bill-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.submit("bill-1"));
        assertEquals("该盘点单已审核", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void submitRejectsWhenStatusConditionMisses() {
        CssdStockCountBill bill = draftBill();
        when(billMapper.selectById("bill-1")).thenReturn(bill);
        when(support.user()).thenReturn(user);
        CssdStaff staff = new CssdStaff();
        staff.setId("staff-1");
        staff.setStaffNo("ADMIN");
        staff.setStaffName("系统管理员");
        when(staffMapper.selectById("staff-1")).thenReturn(staff);
        when(billMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.submit("bill-1"));
        assertEquals("该盘点单已审核", ex.getMessage());
    }

    @Test
    void submitUpdatesDraftBill() {
        CssdStockCountBill bill = draftBill();
        when(billMapper.selectById("bill-1")).thenReturn(bill);
        when(support.user()).thenReturn(user);
        CssdStaff staff = new CssdStaff();
        staff.setId("staff-1");
        staff.setStaffNo("ADMIN");
        staff.setStaffName("系统管理员");
        when(staffMapper.selectById("staff-1")).thenReturn(staff);
        when(billMapper.update(any(), any())).thenReturn(1);

        CssdStockCountBill result = service.submit("bill-1");
        assertEquals("counted", result.getBillStatus());
        verify(billMapper).update(any(), any());
    }

    @Test
    void adjustRejectsAlreadyDoneBill() {
        CssdStockCountBill bill = draftBill();
        bill.setBillStatus("counted");
        bill.setProfitLossStatus("done");
        when(billMapper.selectById("bill-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.adjustProfitLoss("bill-1"));
        assertEquals("该盘点单已做盈亏处理", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void adjustRejectsWhenClaimMisses() {
        CssdStockCountBill bill = draftBill();
        bill.setBillStatus("counted");
        when(billMapper.selectById("bill-1")).thenReturn(bill);
        when(support.now()).thenReturn(OffsetDateTime.now());
        when(billMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.adjustProfitLoss("bill-1"));
        assertEquals("该盘点单已做盈亏处理", ex.getMessage());
        verify(itemMapper, never()).selectList(any());
    }

    @Test
    void deleteRejectsCountedBill() {
        CssdStockCountBill bill = draftBill();
        bill.setBillStatus("counted");
        when(billMapper.selectById("bill-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.delete("bill-1"));
        assertEquals("已审核盘点单不可删除", ex.getMessage());
        verify(billMapper, never()).deleteById("bill-1");
    }

    @Test
    void adjustIsolatesShortagePack() {
        CssdStockCountBill bill = draftBill();
        bill.setBillStatus("counted");
        when(billMapper.selectById("bill-1")).thenReturn(bill);
        when(support.now()).thenReturn(OffsetDateTime.now());
        when(support.user()).thenReturn(user);
        when(billMapper.update(any(), any())).thenReturn(1);
        CssdStockCountItem item = new CssdStockCountItem();
        item.setBillId("bill-1");
        item.setInstanceId("inst-1");
        item.setQty(1);
        item.setCountQty(0);
        item.setCountedFlag(1);
        when(itemMapper.selectList(any())).thenReturn(List.of(item));
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setOrgId("org-1");
        inst.setStatus("stored");
        when(instanceMapper.selectById("inst-1")).thenReturn(inst);
        when(instanceMapper.update(any(), any())).thenReturn(1);

        CssdStockCountBill result = service.adjustProfitLoss("bill-1");
        assertEquals("done", result.getProfitLossStatus());
        verify(instanceMapper).update(any(), any());
    }

    private CssdStockCountBill draftBill() {
        CssdStockCountBill bill = new CssdStockCountBill();
        bill.setId("bill-1");
        bill.setOrgId("org-1");
        bill.setBillStatus("draft");
        bill.setCountKind("warehouse");
        return bill;
    }
}
