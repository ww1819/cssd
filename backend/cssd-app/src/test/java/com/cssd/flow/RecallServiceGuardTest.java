package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecallLogMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
import com.cssd.security.LoginUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecallServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdRecallMapper recallMapper;
    @Mock private CssdRecallItemMapper itemMapper;
    @Mock private CssdRecallLogMapper logMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;

    private RecallService service;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdPackInstance.class);
    }

    @BeforeEach
    void setUp() {
        service = new RecallService(support, recallMapper, itemMapper, logMapper, instanceMapper);
    }

    @Test
    void isolatePackRejectsWhenStatusConditionMisses() {
        LoginUser user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
        when(support.user()).thenReturn(user);
        when(support.now()).thenReturn(OffsetDateTime.now());
        when(instanceMapper.update(any(), any())).thenReturn(0);
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setBarcode("PK-001");
        inst.setStatus("stored");

        BizException ex = assertThrows(BizException.class, () -> service.isolatePack(inst));
        assertEquals("包状态已变化，不能召回: PK-001", ex.getMessage());
    }
}
