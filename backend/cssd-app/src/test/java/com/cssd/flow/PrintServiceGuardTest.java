package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPrintLog;
import com.cssd.infra.entity.CssdPrintTemplate;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPrintLogMapper;
import com.cssd.infra.mapper.CssdPrintTemplateMapper;
import com.cssd.infra.mapper.CssdRfidBindLogMapper;
import com.cssd.security.LoginUser;
import com.cssd.security.OrgScope;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrintServiceGuardTest {
    @Mock private CssdPrintTemplateMapper templateMapper;
    @Mock private CssdPrintLogMapper logMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdRfidBindLogMapper rfidMapper;
    @Mock private OrgScope orgScope;

    private PrintService service;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdPackInstance.class, CssdPrintTemplate.class);
    }

    @BeforeEach
    void setUp() {
        service = new PrintService(templateMapper, logMapper, instanceMapper, rfidMapper, orgScope, true);
        LoginUser user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void printRejectsPackedPack() {
        CssdPackInstance inst = checkedPack();
        inst.setStatus("packed");
        inst.setCheckedAt(null);
        inst.setCheckerName(null);
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.printInstance("PK-001", "process", false));
        assertEquals("核包通过后才能打印", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void printRejectsVoidedPack() {
        CssdPackInstance inst = checkedPack();
        inst.setStatus("voided");
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.printInstance("PK-001", "process", false));
        assertEquals("已作废的包装不能打印", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void legalPrintRejectsUnlockedExpireDate() {
        CssdPackInstance inst = checkedPack();
        inst.setExpireDate(null);
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        CssdPrintTemplate tpl = new CssdPrintTemplate();
        tpl.setLabelPhase("legal");
        tpl.setIsActive(1);
        tpl.setLayoutJson("{}");
        when(templateMapper.selectOne(any())).thenReturn(tpl);

        BizException ex = assertThrows(BizException.class, () -> service.printInstance("PK-001", "legal", false));
        assertEquals("失效日未锁定，禁止打法规签", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void printRejectsWhenStatusConditionMisses() {
        CssdPackInstance inst = checkedPack();
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        CssdPrintTemplate tpl = new CssdPrintTemplate();
        tpl.setLabelPhase("process");
        tpl.setIsActive(1);
        tpl.setTemplateCode("PROC");
        when(templateMapper.selectOne(any())).thenReturn(tpl);
        when(instanceMapper.update(any(), any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> service.printInstance("PK-001", "process", false));
        assertEquals("包状态已变化，不能打印: PK-001", ex.getMessage());
        verify(logMapper, never()).insert(any(CssdPrintLog.class));
    }

    private CssdPackInstance checkedPack() {
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setOrgId("org-1");
        inst.setBarcode("PK-001");
        inst.setTemplateCode("T1");
        inst.setTemplateName("手术包");
        inst.setStatus("checked");
        inst.setCheckerName("张核包");
        inst.setExpireDate(LocalDate.now().plusDays(7));
        return inst;
    }
}
