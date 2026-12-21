package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.ReturnCreateRequest;
import com.manji.universityassets.entity.AssetBorrow;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetReturn;
import com.manji.universityassets.mapper.AssetBorrowMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetReturnMapper;
import com.manji.universityassets.service.ReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ReturnServiceImpl implements ReturnService {

    private static final int ASSET_STATUS_IDLE = 1;
    private static final int ASSET_STATUS_IN_USE = 2;

    private static final int BORROW_STATUS_BORROWING = 1;
    private static final int BORROW_STATUS_RETURNED = 2;

    private static final int RETURN_STATUS_PENDING_CONFIRM = 0;
    private static final int RETURN_STATUS_CONFIRMED = 1;

    private static final int CONDITION_INTACT = 1;
    private static final int CONDITION_MINOR_DAMAGE = 2;
    private static final int CONDITION_SEVERE_DAMAGE = 3;

    private static final String BILL_TYPE_RETURN = "RETURN";

    private final AssetReturnMapper assetReturnMapper;
    private final AssetBorrowMapper assetBorrowMapper;
    private final AssetInfoMapper assetInfoMapper;
    private final AssetFlowLogMapper assetFlowLogMapper;

    @Override
    public synchronized R<AssetReturn> createReturn(ReturnCreateRequest request) {
        if (request == null || request.getBorrowId() == null) {
            return R.fail("借用单ID不能为空");
        }
        if (request.getReturnUserId() == null) {
            return R.fail("归还人ID不能为空");
        }

        int conditionType = request.getConditionType() != null ? request.getConditionType() : CONDITION_INTACT;
        if (conditionLabel(conditionType) == null) {
            return R.fail("设备完好状态参数无效");
        }

        AssetBorrow borrow = assetBorrowMapper.selectById(request.getBorrowId());
        if (borrow == null || !Integer.valueOf(BORROW_STATUS_BORROWING).equals(borrow.getStatus())) {
            return R.fail("借用单不存在或不在借用中");
        }

        AssetInfo asset = assetInfoMapper.selectById(borrow.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_IN_USE).equals(asset.getStatus())) {
            return R.fail("对应资产不存在或不在用");
        }

        Long pendingCount = assetReturnMapper.selectCount(
                new LambdaQueryWrapper<AssetReturn>()
                        .eq(AssetReturn::getBorrowId, borrow.getId())
                        .eq(AssetReturn::getStatus, RETURN_STATUS_PENDING_CONFIRM)
        );
        if (pendingCount != null && pendingCount > 0) {
            return R.fail("该借用单已存在待确认归还单");
        }

        AssetReturn assetReturn = new AssetReturn();
        assetReturn.setBillNo(BillCodeUtils.nextDailyCode("GH", assetReturnMapper::selectMaxBillNoByPrefix));
        assetReturn.setBorrowId(borrow.getId());
        assetReturn.setAssetId(borrow.getAssetId());
        assetReturn.setReturnUserId(request.getReturnUserId());
        assetReturn.setReturnTime(LocalDateTime.now());
        assetReturn.setConditionType(conditionType);
        assetReturn.setDamageDesc(request.getDamageDesc());
        assetReturn.setStatus(RETURN_STATUS_PENDING_CONFIRM);
        assetReturn.setDeleted(0);

        assetReturnMapper.insert(assetReturn);
        return R.ok(assetReturn);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetReturn> confirmReturn(Long id, Long operatorId) {
        if (id == null) {
            return R.fail("归还单ID不能为空");
        }
        if (operatorId == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetReturn assetReturn = assetReturnMapper.selectById(id);
        if (assetReturn == null) {
            return R.fail("归还单不存在");
        }
        if (!Integer.valueOf(RETURN_STATUS_PENDING_CONFIRM).equals(assetReturn.getStatus())) {
            return R.fail("归还单状态不是待确认");
        }

        AssetBorrow borrow = assetBorrowMapper.selectById(assetReturn.getBorrowId());
        if (borrow == null || !Integer.valueOf(BORROW_STATUS_BORROWING).equals(borrow.getStatus())) {
            return R.fail("关联借用单状态不是借用中");
        }

        AssetInfo asset = assetInfoMapper.selectById(assetReturn.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_IN_USE).equals(asset.getStatus())) {
            return R.fail("关联资产状态不是在用");
        }

        String conditionText = conditionLabel(assetReturn.getConditionType());
        if (conditionText == null) {
            return R.fail("设备完好状态参数无效");
        }

        LocalDateTime now = LocalDateTime.now();

        assetReturn.setStatus(RETURN_STATUS_CONFIRMED);
        assetReturn.setConfirmUserId(operatorId);
        assetReturnMapper.updateById(assetReturn);

        borrow.setStatus(BORROW_STATUS_RETURNED);
        borrow.setActualReturnTime(now);
        assetBorrowMapper.updateById(borrow);

        assetInfoMapper.update(null, new LambdaUpdateWrapper<AssetInfo>()
                .eq(AssetInfo::getId, asset.getId())
                .set(AssetInfo::getStatus, ASSET_STATUS_IDLE)
                .set(AssetInfo::getCurrentDeptId, null)
                .set(AssetInfo::getCurrentUserId, null));

        AssetFlowLog flowLog = new AssetFlowLog();
        flowLog.setAssetId(asset.getId());
        flowLog.setBillType(BILL_TYPE_RETURN);
        flowLog.setBillId(assetReturn.getId());
        flowLog.setBillNo(assetReturn.getBillNo());
        flowLog.setFromStatus(ASSET_STATUS_IN_USE);
        flowLog.setToStatus(ASSET_STATUS_IDLE);
        flowLog.setOperatorId(operatorId);
        flowLog.setOperateTime(now);
        flowLog.setRemark("归还确认（" + conditionText + "）");
        assetFlowLogMapper.insert(flowLog);

        return R.ok(assetReturn);
    }

    private String conditionLabel(Integer conditionType) {
        if (conditionType == null) {
            return null;
        }
        return switch (conditionType) {
            case CONDITION_INTACT -> "完好";
            case CONDITION_MINOR_DAMAGE -> "轻微损坏";
            case CONDITION_SEVERE_DAMAGE -> "严重损坏";
            default -> null;
        };
    }

    @Override
    public R<IPage<AssetReturn>> pageReturns(Integer page, Integer size, Integer status) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetReturn> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetReturn> wrapper = new LambdaQueryWrapper<AssetReturn>()
                .eq(status != null, AssetReturn::getStatus, status)
                .orderByDesc(AssetReturn::getId);

        IPage<AssetReturn> result = assetReturnMapper.selectPage(pageParam, wrapper);
        return R.ok(result);
    }
}
