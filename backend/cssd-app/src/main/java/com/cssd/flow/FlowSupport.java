package com.cssd.flow;

import com.cssd.common.IdUtils;
import com.cssd.infra.entity.CssdArea;
import com.cssd.infra.entity.CssdCampus;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.mapper.CssdAreaMapper;
import com.cssd.infra.mapper.CssdCampusMapper;
import com.cssd.infra.mapper.CssdDeptMapper;
import com.cssd.security.LoginUser;
import com.cssd.security.OrgScope;
import com.cssd.security.SecurityUtils;
import com.cssd.sys.BillNoService;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class FlowSupport {
    private final CssdDeptMapper deptMapper;
    private final CssdAreaMapper areaMapper;
    private final CssdCampusMapper campusMapper;
    private final BillNoService billNoService;
    private final OrgScope orgScope;

    public FlowSupport(CssdDeptMapper deptMapper, CssdAreaMapper areaMapper, CssdCampusMapper campusMapper,
                       BillNoService billNoService, OrgScope orgScope) {
        this.deptMapper = deptMapper;
        this.areaMapper = areaMapper;
        this.campusMapper = campusMapper;
        this.billNoService = billNoService;
        this.orgScope = orgScope;
    }

    public LoginUser user() {
        return SecurityUtils.requireUser();
    }

    public String billNo(String prefix) {
        return billNoService.next(prefix);
    }

    public String recycleBillNo() {
        return billNoService.nextRecycleHsc();
    }

    public String distApplyBillNo() {
        return billNoService.nextDistApplyFf();
    }

    public String id() {
        return IdUtils.uuid7();
    }

    public CssdDept dept(String deptId) {
        CssdDept d = deptMapper.selectById(deptId);
        if (d == null) {
            throw new com.cssd.common.BizException("科室不存在");
        }
        requireOrg(resolveDeptOrgId(d.getCampusId()));
        return d;
    }

    public OffsetDateTime now() {
        return OffsetDateTime.now();
    }

    public void requireStatus(CssdPackInstance inst, String... allowed) {
        for (String s : allowed) {
            if (s.equals(inst.getStatus())) {
                return;
            }
        }
        throw new com.cssd.common.BizException("当前状态不允许此操作: " + inst.getStatus());
    }

    public boolean isExpired(CssdPackInstance inst) {
        return inst.getExpireDate() != null && inst.getExpireDate().isBefore(java.time.LocalDate.now());
    }

    public void requireOrg(String orgId) {
        orgScope.requireAccess(orgId);
    }

    public String resolveDeptOrgId(String campusOrOrgId) {
        if (campusOrOrgId == null || campusOrOrgId.isBlank()) {
            return orgScope.currentOrgId();
        }
        CssdArea area = areaMapper.selectById(campusOrOrgId);
        if (area != null) return area.getOrgId();
        CssdCampus campus = campusMapper.selectById(campusOrOrgId);
        if (campus != null && (campus.getOrgId() == null || campus.getOrgId().isBlank())) {
            return campus.getId();
        }
        return campusOrOrgId;
    }

    /** 新建业务写入当前机构；平台账号用 fallback（科室/模板/设备所属机构） */
    public String writeOrgId(String fallbackOrgId) {
        String orgId = orgScope.writeOrgId(fallbackOrgId);
        if (orgId == null || orgId.isBlank()) {
            throw new com.cssd.common.BizException(400, "无法确定所属组织机构");
        }
        orgScope.requireAccess(orgId);
        return orgId;
    }

    public String orgCodeOf(String orgId) {
        return orgScope.orgCodeOf(orgId);
    }

    public void applyListFilter(com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<?> w) {
        orgScope.applyListFilter(w);
    }
}
