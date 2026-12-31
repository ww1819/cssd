package com.cssd.md;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdAuthAccount;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdAuthAccountMapper;
import com.cssd.infra.mapper.CssdDeptMapper;
import com.cssd.infra.mapper.CssdDeviceMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackReturnBillMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdStockCountBillMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import org.springframework.stereotype.Component;

/** 院区 / 仓库删除前检查是否已被业务或关联主数据引用 */
@Component
public class MdDeleteGuard {
    private final CssdWarehouseMapper warehouseMapper;
    private final CssdDeptMapper deptMapper;
    private final CssdDeviceMapper deviceMapper;
    private final CssdApplyBillMapper applyBillMapper;
    private final CssdDistBillMapper distBillMapper;
    private final CssdPackInstanceMapper packInstanceMapper;
    private final CssdRecallItemMapper recallItemMapper;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdPackReturnBillMapper packReturnBillMapper;
    private final CssdReturnBillMapper returnBillMapper;
    private final CssdSterLoadMapper sterLoadMapper;
    private final CssdStockCountBillMapper stockCountBillMapper;
    private final CssdAuthAccountMapper authAccountMapper;

    public MdDeleteGuard(CssdWarehouseMapper warehouseMapper,
                         CssdDeptMapper deptMapper,
                         CssdDeviceMapper deviceMapper,
                         CssdApplyBillMapper applyBillMapper,
                         CssdDistBillMapper distBillMapper,
                         CssdPackInstanceMapper packInstanceMapper,
                         CssdRecallItemMapper recallItemMapper,
                         CssdRecycleBillMapper recycleBillMapper,
                         CssdUseCheckMapper useCheckMapper,
                         CssdPackReturnBillMapper packReturnBillMapper,
                         CssdReturnBillMapper returnBillMapper,
                         CssdSterLoadMapper sterLoadMapper,
                         CssdStockCountBillMapper stockCountBillMapper,
                         CssdAuthAccountMapper authAccountMapper) {
        this.warehouseMapper = warehouseMapper;
        this.deptMapper = deptMapper;
        this.deviceMapper = deviceMapper;
        this.applyBillMapper = applyBillMapper;
        this.distBillMapper = distBillMapper;
        this.packInstanceMapper = packInstanceMapper;
        this.recallItemMapper = recallItemMapper;
        this.recycleBillMapper = recycleBillMapper;
        this.useCheckMapper = useCheckMapper;
        this.packReturnBillMapper = packReturnBillMapper;
        this.returnBillMapper = returnBillMapper;
        this.sterLoadMapper = sterLoadMapper;
        this.stockCountBillMapper = stockCountBillMapper;
        this.authAccountMapper = authAccountMapper;
    }

    public void requireAreaDeletable(String areaId) {
        if (areaId == null || areaId.isBlank()) {
            return;
        }
        if (countEq(warehouseMapper, "campus_id", areaId)
                || countEq(deptMapper, "campus_id", areaId)
                || countEq(deviceMapper, "campus_id", areaId)
                || countEq(applyBillMapper, "campus_id", areaId)
                || countEq(distBillMapper, "campus_id", areaId)
                || countEq(packInstanceMapper, "loc_campus_id", areaId)
                || countEq(recallItemMapper, "loc_campus_id", areaId)
                || countEq(recycleBillMapper, "campus_id", areaId)
                || countEq(useCheckMapper, "campus_id", areaId)) {
            throw new BizException(400, "该院区已存在业务数据，不能删除");
        }
    }

    public void requireWarehouseDeletable(String warehouseId) {
        if (warehouseId == null || warehouseId.isBlank()) {
            return;
        }
        if (countEq(packInstanceMapper, "warehouse_id", warehouseId)
                || countEq(sterLoadMapper, "warehouse_id", warehouseId)
                || countEq(stockCountBillMapper, "warehouse_id", warehouseId)
                || countEq(applyBillMapper, "warehouse_id", warehouseId)
                || countEq(returnBillMapper, "warehouse_id", warehouseId)
                || countEq(packReturnBillMapper, "warehouse_id", warehouseId)
                || authAccountMapper.selectCount(new QueryWrapper<CssdAuthAccount>()
                .like("warehouse_auth", "\"" + warehouseId + "\"")) > 0) {
            throw new BizException(400, "该仓库已存在业务数据，不能删除");
        }
    }

    private static <T> boolean countEq(com.baomidou.mybatisplus.core.mapper.BaseMapper<T> mapper,
                                       String column, String id) {
        return mapper.selectCount(new QueryWrapper<T>().eq(column, id)) > 0;
    }
}
