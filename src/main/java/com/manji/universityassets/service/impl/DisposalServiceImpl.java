package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.DisposalCreateRequest;
import com.manji.universityassets.entity.AssetDisposal;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetDisposalMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.DisposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class DisposalServiceImpl implements DisposalService {

    private static final int ASSET_STATUS_IDLE = 1;
    private static final int ASSET_STATUS_PENDING_DISPOSAL = 5;
    private static final int ASSET_STATUS_DISPOSED = 6;

    private static final int DISPOSAL_STATUS_LEVEL1 = 0;
    private static final int DISPOSAL_STATUS_LEVEL2 = 1;
    private static final int DISPOSAL_STATUS_LEVEL3 = 2;
    private static final int DISPOSAL_STATUS_APPROVED = 3;
    private static final int DISPOSAL_STATUS_REJECTED = 4;

    private static final String BILL_TYPE_DISPOSAL = "DISPOSAL";

    private final AssetDisposalMapper assetDisposalMapper;
    private final AssetInfoMapper assetInfoMapper;
    private final AssetFlowLogMapper assetFlowLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public synchronized R<AssetDisposal> createDisposal(DisposalCreateRequest request) {
        if (request == null || request.getAssetId() == null) {
            return R.fail("资产ID不能为空");
        }
        if (request.getApplyUserId() == null) {
            return R.fail("申请人ID不能为空");
        }
        if (!StringUtils.hasText(request.getReason())) {
            return R.fail("处置原因不能为空");
        }

        AssetInfo asset = assetInfoMapper.selectById(request.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_IDLE).equals(asset.getStatus())) {
            return R.fail("仅闲置状态的资产可提交处置申请");
        }

        LocalDateTime now = LocalDateTime.now();

        AssetDisposal disposal = new AssetDisposal();
        disposal.setBillNo(BillCodeUtils.nextDailyCode("CZ", assetDisposalMapper::selectMaxBillNoByPrefix));
        disposal.setAssetId(asset.getId());
        disposal.setDisposalType(request.getDisposalType() != null ? request.getDisposalType() : 1);
        disposal.setReason(request.getReason().trim());
        disposal.setApplyUserId(request.getApplyUserId());
        disposal.setApplyTime(now);
        disposal.setResidualValue(BigDecimal.ZERO);
        disposal.setStatus(DISPOSAL_STATUS_LEVEL1);
        disposal.setDeleted(0);
        assetDisposalMapper.insert(disposal);

        asset.setStatus(ASSET_STATUS_PENDING_DISPOSAL);
        assetInfoMapper.updateById(asset);

        writeDisposalFlowLog(disposal, ASSET_STATUS_IDLE, ASSET_STATUS_PENDING_DISPOSAL,
                request.getApplyUserId(), now, "提交处置申请");

        return R.ok(disposal);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetDisposal> approveDisposal(Long id, Long operatorId, BigDecimal residualValue) {
        R<DisposalContext> check = loadAndValidatePending(id, operatorId);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetDisposal disposal = check.getData().disposal();
        AssetInfo asset = check.getData().asset();

        LocalDateTime now = LocalDateTime.now();
        int currentStatus = disposal.getStatus();

        if (currentStatus == DISPOSAL_STATUS_LEVEL1) {
            if (disposal.getDeptApproveUserId() != null) {
                return R.fail("一级审批已完成，不能重复审批");
            }
            disposal.setDeptApproveUserId(operatorId);
            disposal.setDeptApproveTime(now);
            disposal.setStatus(DISPOSAL_STATUS_LEVEL2);
            assetDisposalMapper.updateById(disposal);
        } else if (currentStatus == DISPOSAL_STATUS_LEVEL2) {
            if (disposal.getAssetApproveUserId() != null) {
                return R.fail("二级审批已完成，不能重复审批");
            }
            disposal.setAssetApproveUserId(operatorId);
            disposal.setAssetApproveTime(now);
            disposal.setStatus(DISPOSAL_STATUS_LEVEL3);
            assetDisposalMapper.updateById(disposal);
        } else {
            if (disposal.getSchoolApproveUserId() != null) {
                return R.fail("三级审批已完成，不能重复审批");
            }
            disposal.setSchoolApproveUserId(operatorId);
            disposal.setSchoolApproveTime(now);
            disposal.setStatus(DISPOSAL_STATUS_APPROVED);
            if (residualValue != null) {
                disposal.setResidualValue(residualValue);
            }
            assetDisposalMapper.updateById(disposal);

            assetInfoMapper.update(null, new LambdaUpdateWrapper<AssetInfo>()
                    .eq(AssetInfo::getId, asset.getId())
                    .set(AssetInfo::getStatus, ASSET_STATUS_DISPOSED)
                    .set(AssetInfo::getCurrentDeptId, null)
                    .set(AssetInfo::getCurrentUserId, null));

            writeDisposalFlowLog(disposal, ASSET_STATUS_PENDING_DISPOSAL, ASSET_STATUS_DISPOSED,
                    operatorId, now, "处置三级审批通过");
        }

        return R.ok(disposal);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetDisposal> rejectDisposal(Long id, Long operatorId) {
        R<DisposalContext> check = loadAndValidatePending(id, operatorId);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetDisposal disposal = check.getData().disposal();
        AssetInfo asset = check.getData().asset();

        String levelText = switch (disposal.getStatus()) {
            case DISPOSAL_STATUS_LEVEL1 -> "一级审批（部门）";
            case DISPOSAL_STATUS_LEVEL2 -> "二级审批（资产管理部门）";
            default -> "三级审批（校级）";
        };

        disposal.setStatus(DISPOSAL_STATUS_REJECTED);
        assetDisposalMapper.updateById(disposal);

        asset.setStatus(ASSET_STATUS_IDLE);
        assetInfoMapper.updateById(asset);

        writeDisposalFlowLog(disposal, ASSET_STATUS_PENDING_DISPOSAL, ASSET_STATUS_IDLE,
                operatorId, LocalDateTime.now(), levelText + "驳回");

        return R.ok(disposal);
    }

    @Override
    public R<IPage<AssetDisposal>> pageDisposals(Integer page, Integer size, Integer status, Long assetId) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetDisposal> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetDisposal> wrapper = new LambdaQueryWrapper<AssetDisposal>()
                .eq(status != null, AssetDisposal::getStatus, status)
                .eq(assetId != null, AssetDisposal::getAssetId, assetId)
                .orderByDesc(AssetDisposal::getId);

        return R.ok(assetDisposalMapper.selectPage(pageParam, wrapper));
    }

    private R<DisposalContext> loadAndValidatePending(Long id, Long operatorId) {
        if (id == null) {
            return R.fail("处置单ID不能为空");
        }
        if (operatorId == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetDisposal disposal = assetDisposalMapper.selectById(id);
        if (disposal == null) {
            return R.fail("处置单不存在");
        }
        Integer status = disposal.getStatus();
        if (status == null || (status != DISPOSAL_STATUS_LEVEL1
                && status != DISPOSAL_STATUS_LEVEL2
                && status != DISPOSAL_STATUS_LEVEL3)) {
            return R.fail("处置单当前状态不允许审批操作");
        }
        if (Objects.equals(operatorId, disposal.getApplyUserId())) {
            return R.fail("审批人不能与申请人相同");
        }

        AssetInfo asset = assetInfoMapper.selectById(disposal.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_PENDING_DISPOSAL).equals(asset.getStatus())) {
            return R.fail("关联资产不存在或不在待处置状态");
        }

        return R.ok(new DisposalContext(disposal, asset));
    }

    private void writeDisposalFlowLog(AssetDisposal disposal, int fromStatus, int toStatus,
                                      Long operatorId, LocalDateTime operateTime, String remark) {
        AssetFlowLog flowLog = new AssetFlowLog();
        flowLog.setAssetId(disposal.getAssetId());
        flowLog.setBillType(BILL_TYPE_DISPOSAL);
        flowLog.setBillId(disposal.getId());
        flowLog.setBillNo(disposal.getBillNo());
        flowLog.setFromStatus(fromStatus);
        flowLog.setToStatus(toStatus);
        flowLog.setOperatorId(operatorId);
        flowLog.setOperateTime(operateTime);
        flowLog.setRemark(remark);
        assetFlowLogMapper.insert(flowLog);
    }

    private record DisposalContext(AssetDisposal disposal, AssetInfo asset) {
    }
}
