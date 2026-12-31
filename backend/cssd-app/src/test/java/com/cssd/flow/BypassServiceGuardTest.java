package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdOnceIo;
import com.cssd.infra.entity.CssdOnceLot;
import com.cssd.infra.mapper.CssdOnceIoMapper;
import com.cssd.infra.mapper.CssdOnceItemMapper;
import com.cssd.infra.mapper.CssdOnceLotMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdVendorMapper;
import com.cssd.security.LoginUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BypassServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdPackTemplateMapper templateMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdStaffMapper staffMapper;
    @Mock private CssdVendorMapper vendorMapper;
    @Mock private CssdOnceLotMapper lotMapper;
    @Mock private CssdOnceItemMapper itemMapper;
    @Mock private CssdOnceIoMapper ioMapper;

    private BypassService service;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdOnceLot.class);
    }

    @BeforeEach
    void setUp() {
        service = new BypassService(support, templateMapper, instanceMapper, staffMapper, vendorMapper,
                lotMapper, itemMapper, ioMapper);
        LoginUser user = new LoginUser();
        user.setStaffId("staff-1");
        when(support.user()).thenReturn(user);
    }

    @Test
    void outboundRejectsBlockedLot() {
        CssdOnceLot lot = lot(5);
        lot.setIsBlocked(1);
        when(lotMapper.selectById("lot-1")).thenReturn(lot);

        BizException ex = assertThrows(BizException.class, () -> service.onceIo(outBody(1)));
        assertEquals("批次已禁用", ex.getMessage());
        verify(lotMapper, never()).update(any(), any());
    }

    @Test
    void outboundRejectsExpiredLot() {
        CssdOnceLot lot = lot(5);
        lot.setExpireDate(LocalDate.now().minusDays(1));
        when(lotMapper.selectById("lot-1")).thenReturn(lot);

        BizException ex = assertThrows(BizException.class, () -> service.onceIo(outBody(1)));
        assertEquals("批次已过期", ex.getMessage());
        verify(lotMapper, never()).update(any(), any());
    }

    @Test
    void outboundRejectsInsufficientStock() {
        when(lotMapper.selectById("lot-1")).thenReturn(lot(1));

        BizException ex = assertThrows(BizException.class, () -> service.onceIo(outBody(2)));
        assertEquals("库存不足", ex.getMessage());
        verify(lotMapper, never()).update(any(), any());
    }

    @Test
    void outboundRejectsWhenStockConditionMisses() {
        when(lotMapper.selectById("lot-1")).thenReturn(lot(5));
        when(lotMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.onceIo(outBody(1)));
        assertEquals("库存不足", ex.getMessage());
        verify(ioMapper, never()).insert(any(CssdOnceIo.class));
    }

    @Test
    void inboundRejectsWhenQtyConditionMisses() {
        when(lotMapper.selectById("lot-1")).thenReturn(lot(5));
        when(lotMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.onceIo(Map.of(
                "lotId", "lot-1",
                "ioKind", "in",
                "qty", 1
        )));
        assertEquals("批次库存已变化，请重试", ex.getMessage());
        verify(ioMapper, never()).insert(any(CssdOnceIo.class));
    }

    private CssdOnceLot lot(int qty) {
        CssdOnceLot lot = new CssdOnceLot();
        lot.setId("lot-1");
        lot.setOrgId("org-1");
        lot.setQtyOnHand(qty);
        lot.setIsBlocked(0);
        lot.setExpireDate(LocalDate.now().plusDays(30));
        return lot;
    }

    private Map<String, Object> outBody(int qty) {
        return Map.of("lotId", "lot-1", "ioKind", "out", "qty", qty);
    }
}
