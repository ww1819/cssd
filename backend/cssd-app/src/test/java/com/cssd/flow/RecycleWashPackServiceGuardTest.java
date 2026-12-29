package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.mapper.CssdBasketMapper;
import com.cssd.infra.mapper.CssdDeviceMapper;
import com.cssd.infra.mapper.CssdDeviceProgramMapper;
import com.cssd.infra.mapper.CssdPackInstanceItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackMaterialMapper;
import com.cssd.infra.mapper.CssdPackTemplateItemMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.infra.mapper.CssdWashItemMapper;
import com.cssd.security.LoginUser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecycleWashPackServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdRecycleBillMapper recycleBillMapper;
    @Mock private CssdRecycleItemMapper recycleItemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdPackInstanceItemMapper instanceItemMapper;
    @Mock private CssdPackTemplateMapper templateMapper;
    @Mock private CssdPackTemplateItemMapper templateItemMapper;
    @Mock private CssdPackMaterialMapper materialMapper;
    @Mock private CssdBasketMapper basketMapper;
    @Mock private CssdWashBatchMapper washBatchMapper;
    @Mock private CssdWashItemMapper washItemMapper;
    @Mock private CssdDeviceMapper deviceMapper;
    @Mock private CssdDeviceProgramMapper programMapper;
    @Mock private CssdStaffMapper staffMapper;

    private RecycleWashPackService service;
    private LoginUser user;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdPackInstance.class, CssdRecycleBill.class);
    }

    @BeforeEach
    void setUp() {
        service = new RecycleWashPackService(support, recycleBillMapper, recycleItemMapper, instanceMapper,
                instanceItemMapper, templateMapper, templateItemMapper, materialMapper, basketMapper,
                washBatchMapper, washItemMapper, deviceMapper, programMapper, staffMapper);
        user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
    }

    @Test
    void recycleRejectsStoredPack() {
        when(support.user()).thenReturn(user);
        when(support.dept("dept-1")).thenReturn(dept());
        when(support.resolveDeptOrgId("campus-1")).thenReturn("org-1");
        when(support.writeOrgId(any())).thenReturn("org-1");
        when(support.orgCodeOf("org-1")).thenReturn("ORG");
        when(support.id()).thenReturn("bill-1", "item-1");
        when(support.now()).thenReturn(java.time.OffsetDateTime.now());
        when(support.recycleBillNo()).thenReturn("HS-1");
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setOrgId("org-1");
        inst.setBarcode("PK-001");
        inst.setStatus("stored");
        when(instanceMapper.selectOne(any())).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.submitRecycle(Map.of(
                "deptId", "dept-1",
                "items", List.of(Map.of("barcode", "PK-001"))
        )));
        assertEquals("当前状态不得回收: PK-001", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    private com.cssd.infra.entity.CssdDept dept() {
        com.cssd.infra.entity.CssdDept dept = new com.cssd.infra.entity.CssdDept();
        dept.setId("dept-1");
        dept.setDeptCode("D1");
        dept.setDeptName("手术室");
        dept.setCampusId("campus-1");
        return dept;
    }
}
