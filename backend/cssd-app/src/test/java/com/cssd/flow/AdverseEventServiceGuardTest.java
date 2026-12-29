package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdAdverseBill;
import com.cssd.infra.mapper.CssdAdverseBillMapper;
import com.cssd.infra.mapper.CssdAdverseItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.security.LoginUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdverseEventServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdAdverseBillMapper billMapper;
    @Mock private CssdAdverseItemMapper itemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;

    private AdverseEventService service;
    private LoginUser user;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdAdverseBill.class);
    }

    @BeforeEach
    void setUp() {
        service = new AdverseEventService(support, billMapper, itemMapper, instanceMapper);
        user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
    }

    @Test
    void submitRejectsSubmittedBill() {
        CssdAdverseBill bill = draftBill();
        bill.setBillStatus("submitted");
        when(billMapper.selectById("ae-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.submit("ae-1"));
        assertEquals("仅未提交或已驳回不良事件可修改", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void submitRejectsWhenStatusConditionMisses() {
        CssdAdverseBill bill = draftBill();
        when(billMapper.selectById("ae-1")).thenReturn(bill);
        when(support.user()).thenReturn(user);
        when(support.now()).thenReturn(OffsetDateTime.now());
        when(billMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.submit("ae-1"));
        assertEquals("仅未提交或已驳回不良事件可提交", ex.getMessage());
    }

    @Test
    void approveRejectsDraftBill() {
        CssdAdverseBill bill = draftBill();
        when(billMapper.selectById("ae-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.approve("ae-1", Map.of("approveResult", "pass")));
        assertEquals("仅待审批不良事件可审批", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void voidRejectsAlreadyVoidedBill() {
        CssdAdverseBill bill = draftBill();
        bill.setBillStatus("voided");
        when(billMapper.selectById("ae-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.voidBill("ae-1"));
        assertEquals("该不良事件已作废", ex.getMessage());
        verify(billMapper, never()).update(any(), any());
    }

    @Test
    void deleteRejectsSubmittedBill() {
        CssdAdverseBill bill = draftBill();
        bill.setBillStatus("submitted");
        when(billMapper.selectById("ae-1")).thenReturn(bill);

        BizException ex = assertThrows(BizException.class, () -> service.delete("ae-1"));
        assertEquals("仅未提交或已驳回不良事件可修改", ex.getMessage());
        verify(billMapper, never()).deleteById("ae-1");
    }

    private CssdAdverseBill draftBill() {
        CssdAdverseBill bill = new CssdAdverseBill();
        bill.setId("ae-1");
        bill.setOrgId("org-1");
        bill.setBillStatus("draft");
        bill.setEventDesc("湿包");
        return bill;
    }
}
