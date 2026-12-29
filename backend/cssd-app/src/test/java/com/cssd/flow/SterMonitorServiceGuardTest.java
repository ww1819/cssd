package com.cssd.flow;

import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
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
        MpTableInfo.init(CssdPackInstance.class);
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
}
