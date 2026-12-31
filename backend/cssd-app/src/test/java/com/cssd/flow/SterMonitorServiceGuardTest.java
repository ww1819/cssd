package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdWarehouse;
import com.cssd.security.LoginUser;
import com.cssd.infra.mapper.CssdDeviceMapper;
import com.cssd.infra.mapper.CssdDeviceProgramMapper;
import com.cssd.infra.mapper.CssdMonitorMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
import com.cssd.infra.mapper.CssdSterLoadItemMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.sys.DictConfigController;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class SterMonitorServiceGuardTest {
    @Mock private FlowSupport support;
    @Mock private CssdSterLoadMapper loadMapper;
    @Mock private CssdSterLoadItemMapper loadItemMapper;
    @Mock private CssdPackInstanceMapper instanceMapper;
    @Mock private CssdDeviceMapper deviceMapper;
    @Mock private CssdDeviceProgramMapper programMapper;
    @Mock private CssdMonitorMapper monitorMapper;
    @Mock private CssdRecallMapper recallMapper;
    @Mock private CssdRecallItemMapper recallItemMapper;
    @Mock private RecallService recallService;
    @Mock private CssdWarehouseMapper warehouseMapper;
    @Mock private DictConfigController configs;

    private SterMonitorService service;

    @BeforeAll
    static void initMybatis() {
        MpTableInfo.init(CssdPackInstance.class, CssdSterLoad.class, CssdWarehouse.class);
    }

    @BeforeEach
    void setUp() {
        service = new SterMonitorService(support, loadMapper, loadItemMapper, instanceMapper, deviceMapper,
                programMapper, monitorMapper, recallMapper, recallItemMapper, recallService, warehouseMapper,
                configs, new ObjectMapper());
    }

    @Test
    void wetFailRejectsUsedPack() {
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setOrgId("org-1");
        inst.setBarcode("PK-001");
        inst.setStatus("used");
        when(instanceMapper.selectById("inst-1")).thenReturn(inst);

        BizException ex = assertThrows(BizException.class, () -> service.wetFail("inst-1", "湿包"));
        assertEquals("仅灭菌中或灭菌完成的包可登记湿包失败", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }

    @Test
    void releaseRejectsAlreadyReleasedLoad() {
        LoginUser user = new LoginUser();
        user.setStaffId("staff-1");
        when(support.user()).thenReturn(user);
        CssdSterLoad load = new CssdSterLoad();
        load.setId("load-1");
        load.setOrgId("org-1");
        load.setLoadStatus("finished");
        load.setPcdResult("pass");
        load.setChemResult("pass");
        load.setBioResult("pass");
        load.setReleaseStatus("released");
        when(loadMapper.selectById("load-1")).thenReturn(load);
        when(configs.waitBio()).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> service.release("load-1"));
        assertEquals("该锅次已放行", ex.getMessage());
        verify(loadMapper, never()).update(any(), any());
    }

    @Test
    void storeRejectsWithoutWarehouse() {
        LoginUser user = new LoginUser();
        user.setStaffId("staff-1");
        when(support.user()).thenReturn(user);
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId("inst-1");
        inst.setOrgId("org-1");
        inst.setBarcode("PK-001");
        inst.setStatus("released");
        inst.setNeedStore(1);
        when(instanceMapper.selectOne(any())).thenReturn(inst);
        when(warehouseMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.store("PK-001", null));
        assertEquals("请选择入库仓库", ex.getMessage());
        verify(instanceMapper, never()).update(any(), any());
    }
}
