package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReturnApplyServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdReturnBillMapper billMapper;
    @Mock private CssdReturnItemMapper itemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdWarehouseMapper warehouseMapper;

    private ReturnApplyService service;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdReturnBill.class);
    }

    @BeforeEach
    void setUp() {
        service = new ReturnApplyService(support, billMapper, itemMapper, instanceMapper, warehouseMapper);
    }

    @Test
    void approveRejectsAlreadyClosedBill() {
        CssdReturnBill bill = new CssdReturnBill();
        bill.setId("ret-1");
        bill.setOrgId("org-1");
        bill.setBillStatus("closed");
        when(billMapper.selectById("ret-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.approve("ret-1", null));
        assertEquals("该退库申请已审批", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void voidRejectsDraftBill() {
        CssdReturnBill bill = new CssdReturnBill();
        bill.setId("ret-1");
        bill.setOrgId("org-1");
        bill.setBillStatus("draft");
        when(billMapper.selectById("ret-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.voidBill("ret-1"));
        assertEquals("仅待退库申请可作废", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }
}
