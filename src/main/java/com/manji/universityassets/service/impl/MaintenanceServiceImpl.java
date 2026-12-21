package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.MaintenanceCreateRequest;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetMaintenance;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetMaintenanceMapper;
import com.manji.universityassets.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MaintenanceServiceImpl implements MaintenanceService {

    private static final int ASSET_STATUS_IDLE = 1;
    private static final int ASSET_STATUS_IN_USE = 2;
    private static final int ASSET_STATUS_REPAIRING = 4;

    private static final int MAINT_STATUS_PENDING_ACCEPT = 0;
    private static final int MAINT_STATUS_REPAIRING = 1;
    private static final int MAINT_STATUS_REPAIRED = 2;
    private static final int MAINT_STATUS_UNREPAIRABLE = 3;

    private static final int ACCEPT_PASS = 1;
    private static final int ACCEPT_FAIL = 2;
    private static final int ACCEPT_UNREPAIRABLE = 3;

    private static final String BILL_TYPE_MAINTENANCE = "MAINTENANCE";

    private final AssetMaintenanceMapper assetMaintenanceMapper;
    private final AssetInfoMapper assetInfoMapper;
    private final AssetFlowLogMapper assetFlowLogMapper;

    @Override
    public synchronized R<AssetMaintenance> createMaintenance(MaintenanceCreateRequest request) {
        if (request == null || request.getAssetId() == null) {
            return R.fail("资产ID不能为空");
        }
        if (request.getReportUserId() == null) {
            return R.fail("报修人ID不能为空");
        }
        if (!StringUtils.hasText(request.getFaultDesc())) {
            return R.fail("故障描述不能为空");
        }

        AssetInfo asset = assetInfoMapper.selectById(request.getAssetId());
        if (asset == null) {
            return R.fail("资产不存在");
        }
        if (Integer.valueOf(ASSET_STATUS_IN_USE).equals(asset.getStatus())) {
            return R.fail("在用资产请先归还后再报修");
        }
        if (!Integer.valueOf(ASSET_STATUS_IDLE).equals(asset.getStatus())) {
            return R.fail("仅闲置状态的资产可报修");
        }

        AssetMaintenance maintenance = new AssetMaintenance();
        maintenance.setBillNo(BillCodeUtils.nextDailyCode("WX", assetMaintenanceMapper::selectMaxBillNoByPrefix));
        maintenance.setAssetId(asset.getId());
        maintenance.setReportUserId(request.getReportUserId());
        maintenance.setReportTime(LocalDateTime.now());
        maintenance.setFaultDesc(request.getFaultDesc().trim());
        maintenance.setRepairType(request.getRepairType() != null ? request.getRepairType() : 1);
        maintenance.setRepairCompany(request.getRepairCompany());
        maintenance.setRepairCost(BigDecimal.ZERO);
        maintenance.setStatus(MAINT_STATUS_PENDING_ACCEPT);
        maintenance.setDeleted(0);

        assetMaintenanceMapper.insert(maintenance);
        return R.ok(maintenance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetMaintenance> acceptMaintenance(Long id, Long operatorId) {
        R<MaintenanceContext> check = loadAndValidate(id, operatorId, MAINT_STATUS_PENDING_ACCEPT, ASSET_STATUS_IDLE);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetMaintenance maintenance = check.getData().maintenance();
        AssetInfo asset = check.getData().asset();

        maintenance.setStatus(MAINT_STATUS_REPAIRING);
        assetMaintenanceMapper.updateById(maintenance);

        assetInfoMapper.update(null, new LambdaUpdateWrapper<AssetInfo>()
                .eq(AssetInfo::getId, asset.getId())
                .set(AssetInfo::getStatus, ASSET_STATUS_REPAIRING)
                .set(AssetInfo::getCurrentDeptId, null)
                .set(AssetInfo::getCurrentUserId, null));

        writeMaintenanceFlowLog(maintenance, ASSET_STATUS_IDLE, ASSET_STATUS_REPAIRING, operatorId, LocalDateTime.now(), "维修受理送修");
        return R.ok(maintenance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetMaintenance> finishMaintenance(Long id, Long operatorId, Integer acceptResult, BigDecimal repairCost) {
        if (acceptResult == null || (acceptResult != ACCEPT_PASS && acceptResult != ACCEPT_FAIL && acceptResult != ACCEPT_UNREPAIRABLE)) {
            return R.fail("无效的验收结果");
        }

        R<MaintenanceContext> check = loadAndValidate(id, operatorId, MAINT_STATUS_REPAIRING, ASSET_STATUS_REPAIRING);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetMaintenance maintenance = check.getData().maintenance();
        AssetInfo asset = check.getData().asset();

        LocalDateTime now = LocalDateTime.now();
        maintenance.setAcceptUserId(operatorId);
        maintenance.setFinishTime(now);
        maintenance.setAcceptResult(acceptResult);
        if (repairCost != null) {
            maintenance.setRepairCost(repairCost);
        }

        if (acceptResult == ACCEPT_PASS) {
            maintenance.setStatus(MAINT_STATUS_REPAIRED);
            assetMaintenanceMapper.updateById(maintenance);

            asset.setStatus(ASSET_STATUS_IDLE);
            assetInfoMapper.updateById(asset);

            writeMaintenanceFlowLog(maintenance, ASSET_STATUS_REPAIRING, ASSET_STATUS_IDLE, operatorId, now, "修复验收合格");
        } else if (acceptResult == ACCEPT_FAIL) {
            maintenance.setStatus(MAINT_STATUS_REPAIRING);
            assetMaintenanceMapper.updateById(maintenance);
        } else {
            maintenance.setStatus(MAINT_STATUS_UNREPAIRABLE);
            assetMaintenanceMapper.updateById(maintenance);

            asset.setStatus(ASSET_STATUS_IDLE);
            assetInfoMapper.updateById(asset);

            writeMaintenanceFlowLog(maintenance, ASSET_STATUS_REPAIRING, ASSET_STATUS_IDLE, operatorId, now, "无法修复转处置");
        }

        return R.ok(maintenance);
    }

    @Override
    public R<IPage<AssetMaintenance>> pageMaintenances(Integer page, Integer size, Integer status, Long assetId) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetMaintenance> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetMaintenance> wrapper = new LambdaQueryWrapper<AssetMaintenance>()
                .eq(status != null, AssetMaintenance::getStatus, status)
                .eq(assetId != null, AssetMaintenance::getAssetId, assetId)
                .orderByDesc(AssetMaintenance::getId);

        IPage<AssetMaintenance> result = assetMaintenanceMapper.selectPage(pageParam, wrapper);
        return R.ok(result);
    }

    private R<MaintenanceContext> loadAndValidate(Long id, Long operatorId, int expectedMaintStatus, int expectedAssetStatus) {
        if (id == null) {
            return R.fail("维修单ID不能为空");
        }
        if (operatorId == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetMaintenance maintenance = assetMaintenanceMapper.selectById(id);
        if (maintenance == null) {
            return R.fail("维修单不存在");
        }
        if (!Integer.valueOf(expectedMaintStatus).equals(maintenance.getStatus())) {
            return R.fail("维修单状态不正确");
        }

        AssetInfo asset = assetInfoMapper.selectById(maintenance.getAssetId());
        if (asset == null) {
            return R.fail("关联资产不存在");
        }
        if (!Integer.valueOf(expectedAssetStatus).equals(asset.getStatus())) {
            return R.fail("关联资产状态不正确");
        }

        return R.ok(new MaintenanceContext(maintenance, asset));
    }

    private void writeMaintenanceFlowLog(AssetMaintenance maintenance, int fromStatus, int toStatus,
                                         Long operatorId, LocalDateTime operateTime, String remark) {
        AssetFlowLog flowLog = new AssetFlowLog();
        flowLog.setAssetId(maintenance.getAssetId());
        flowLog.setBillType(BILL_TYPE_MAINTENANCE);
        flowLog.setBillId(maintenance.getId());
        flowLog.setBillNo(maintenance.getBillNo());
        flowLog.setFromStatus(fromStatus);
        flowLog.setToStatus(toStatus);
        flowLog.setOperatorId(operatorId);
        flowLog.setOperateTime(operateTime);
        flowLog.setRemark(remark);
        assetFlowLogMapper.insert(flowLog);
    }

    private record MaintenanceContext(AssetMaintenance maintenance, AssetInfo asset) {
    }
}
