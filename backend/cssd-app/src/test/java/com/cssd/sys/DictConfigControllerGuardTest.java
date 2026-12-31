package com.cssd.sys;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdSysConfig;
import com.cssd.infra.mapper.CssdDictMapper;
import com.cssd.infra.mapper.CssdSysConfigMapper;
import com.cssd.security.LoginUser;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DictConfigControllerGuardTest {
    @Mock private CssdDictMapper dictMapper;
    @Mock private CssdSysConfigMapper configMapper;

    private DictConfigController controller;

    @BeforeAll
    static void initMybatis() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, CssdSysConfig.class);
    }

    @BeforeEach
    void setUp() {
        controller = new DictConfigController(dictMapper, configMapper);
        login("admin", "admin");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void operatorCannotUpdateConfig() {
        login("operator", "normal");
        BizException ex = assertThrows(BizException.class,
                () -> controller.updateConfig(Map.of("configKey", "expire.warn.days", "configValue", "5")));
        assertEquals(403, ex.getCode());
        assertEquals("仅管理员/护士长可改参数", ex.getMessage());
        verify(configMapper, never()).updateById(any(CssdSysConfig.class));
        verify(configMapper, never()).insert(any(CssdSysConfig.class));
    }

    @Test
    void unknownKeyRejected() {
        BizException ex = assertThrows(BizException.class,
                () -> controller.updateConfig(Map.of("configKey", "custom.hack", "configValue", "1")));
        assertEquals("未知参数，不能新增未登记项: custom.hack", ex.getMessage());
        verify(configMapper, never()).insert(any(CssdSysConfig.class));
    }

    @Test
    void waitBioRelaxRejected() {
        BizException ex = assertThrows(BizException.class,
                () -> controller.updateConfig(Map.of("configKey", "ster.release.wait_bio", "configValue", "0")));
        assertEquals("放行须等生物保持开启，放宽须另提需求", ex.getMessage());
        verify(configMapper, never()).updateById(any(CssdSysConfig.class));
    }

    @Test
    void hisUrlChangeRejected() {
        BizException ex = assertThrows(BizException.class,
                () -> controller.updateConfig(Map.of("configKey", "his.base-url", "configValue", "http://his.example")));
        assertEquals("一期 HIS 保持 Mock，不能改地址", ex.getMessage());
        verify(configMapper, never()).updateById(any(CssdSysConfig.class));
    }

    @Test
    void invalidDaysRejected() {
        BizException ex = assertThrows(BizException.class,
                () -> controller.updateConfig(Map.of("configKey", "expire.warn.days", "configValue", "0")));
        assertEquals("即将过期提前天数须为 1～3650 的整数", ex.getMessage());
        verify(configMapper, never()).updateById(any(CssdSysConfig.class));
    }

    @Test
    void adminCanUpdateExpireDays() {
        CssdSysConfig row = new CssdSysConfig();
        row.setId("cfg-1");
        row.setConfigKey("expire.warn.days");
        row.setConfigValue("7");
        when(configMapper.selectOne(any())).thenReturn(row);

        controller.updateConfig(Map.of("configKey", "expire.warn.days", "configValue", "5"));

        ArgumentCaptor<CssdSysConfig> captor = ArgumentCaptor.forClass(CssdSysConfig.class);
        verify(configMapper).updateById(captor.capture());
        assertEquals("5", captor.getValue().getConfigValue());
    }

    @Test
    void configItemsFillCatalogDefaults() {
        when(configMapper.selectList(null)).thenReturn(List.of());
        List<Map<String, Object>> rows = controller.configItems().getData();
        assertEquals(SysConfigCatalog.ITEMS.size(), rows.size());
        assertEquals("expire.warn.days", rows.get(2).get("configKey"));
        assertEquals("7", rows.get(2).get("configValue"));
        assertEquals("即将过期提前天数", rows.get(2).get("valueLabel"));
    }

    private static void login(String role, String userType) {
        LoginUser user = new LoginUser();
        user.setStaffId("staff-1");
        user.setStaffNo("ADMIN");
        user.setStaffName("系统管理员");
        user.setRole(role);
        user.setUserType(userType);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
