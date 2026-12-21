package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.TransferCreateRequest;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetTransfer;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetTransferMapper;
import com.manji.universityassets.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {

    private static final int ASSET_STATUS_IDLE = 1;
    private static final int ASSET_STATUS_TRANSFERRING = 3;

    private static final int TRANSFER_STATUS_PENDING_SEND = 0;
    private static final int TRANSFER_STATUS_TRANSFERRING = 1;
    private static final int TRANSFER_STATUS_RECEIVED = 2;
    private static final int TRANSFER_STATUS_REJECTED = 3;

    private static final String BILL_TYPE_TRANSFER = "TRANSFER";

    private final AssetTransferMapper assetTransferMapper;
    private final AssetInfoMapper assetInfoMapper;
    private final AssetFlowLogMapper assetFlowLogMapper;

    @Override
    public synchronized R<AssetTransfer> createTransfer(TransferCreateRequest request) {
        if (request == null || request.getAssetId() == null) {
            return R.fail("资产ID不能为空");
        }
        if (request.getToDeptId() == null) {
            return R.fail("调入部门ID不能为空");
        }
        if (request.getApplyUserId() == null) {
            return R.fail("申请人ID不能为空");
        }

        AssetInfo asset = assetInfoMapper.selectById(request.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_IDLE).equals(asset.getStatus())) {
            return R.fail("仅闲置状态的资产可申请调拨");
        }

        Long fromDeptId = asset.getDeptId();
        if (Objects.equals(fromDeptId, request.getToDeptId())) {
            return R.fail("调入部门不能与当前所属部门相同");
        }

        AssetTransfer transfer = new AssetTransfer();
        transfer.setBillNo(BillCodeUtils.nextDailyCode("DB", assetTransferMapper::selectMaxBillNoByPrefix));
        transfer.setAssetId(asset.getId());
        transfer.setFromDeptId(fromDeptId);
        transfer.setToDeptId(request.getToDeptId());
        transfer.setApplyUserId(request.getApplyUserId());
        transfer.setApplyTime(LocalDateTime.now());
        transfer.setReason(request.getReason());
        transfer.setStatus(TRANSFER_STATUS_PENDING_SEND);
        transfer.setDeleted(0);

        assetTransferMapper.insert(transfer);
        return R.ok(transfer);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetTransfer> sendTransfer(Long id, Long operatorId) {
        R<TransferContext> check = loadAndValidate(id, operatorId, TRANSFER_STATUS_PENDING_SEND, ASSET_STATUS_IDLE);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetTransfer transfer = check.getData().transfer();
        AssetInfo asset = check.getData().asset();

        transfer.setStatus(TRANSFER_STATUS_TRANSFERRING);
        assetTransferMapper.updateById(transfer);

        asset.setStatus(ASSET_STATUS_TRANSFERRING);
        assetInfoMapper.updateById(asset);

        writeTransferFlowLog(transfer, ASSET_STATUS_IDLE, ASSET_STATUS_TRANSFERRING, operatorId, LocalDateTime.now(), "调拨发出");
        return R.ok(transfer);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetTransfer> receiveTransfer(Long id, Long operatorId, String storageLocation) {
        R<TransferContext> check = loadAndValidate(id, operatorId, TRANSFER_STATUS_TRANSFERRING, ASSET_STATUS_TRANSFERRING);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetTransfer transfer = check.getData().transfer();
        AssetInfo asset = check.getData().asset();

        LocalDateTime now = LocalDateTime.now();

        transfer.setStatus(TRANSFER_STATUS_RECEIVED);
        transfer.setReceiveUserId(operatorId);
        transfer.setReceiveTime(now);
        assetTransferMapper.updateById(transfer);

        LambdaUpdateWrapper<AssetInfo> updateWrapper = new LambdaUpdateWrapper<AssetInfo>()
                .eq(AssetInfo::getId, asset.getId())
                .set(AssetInfo::getDeptId, transfer.getToDeptId())
                .set(AssetInfo::getStatus, ASSET_STATUS_IDLE)
                .set(AssetInfo::getCurrentDeptId, null)
                .set(AssetInfo::getCurrentUserId, null);
        if (StringUtils.hasText(storageLocation)) {
            updateWrapper.set(AssetInfo::getStorageLocation, storageLocation.trim());
        }
        assetInfoMapper.update(null, updateWrapper);

        writeTransferFlowLog(transfer, ASSET_STATUS_TRANSFERRING, ASSET_STATUS_IDLE, operatorId, now, "调拨接收");
        return R.ok(transfer);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetTransfer> rejectTransfer(Long id, Long operatorId) {
        R<TransferContext> check = loadAndValidate(id, operatorId, TRANSFER_STATUS_TRANSFERRING, ASSET_STATUS_TRANSFERRING);
        if (check.getCode() != 200) {
            return R.fail(check.getMsg());
        }
        AssetTransfer transfer = check.getData().transfer();
        AssetInfo asset = check.getData().asset();

        transfer.setStatus(TRANSFER_STATUS_REJECTED);
        assetTransferMapper.updateById(transfer);

        asset.setStatus(ASSET_STATUS_IDLE);
        assetInfoMapper.updateById(asset);

        writeTransferFlowLog(transfer, ASSET_STATUS_TRANSFERRING, ASSET_STATUS_IDLE, operatorId, LocalDateTime.now(), "调拨拒收退回");
        return R.ok(transfer);
    }

    @Override
    public R<IPage<AssetTransfer>> pageTransfers(Integer page, Integer size, Integer status, Long toDeptId) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetTransfer> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetTransfer> wrapper = new LambdaQueryWrapper<AssetTransfer>()
                .eq(status != null, AssetTransfer::getStatus, status)
                .eq(toDeptId != null, AssetTransfer::getToDeptId, toDeptId)
                .orderByDesc(AssetTransfer::getId);

        IPage<AssetTransfer> result = assetTransferMapper.selectPage(pageParam, wrapper);
        return R.ok(result);
    }

    private R<TransferContext> loadAndValidate(Long id, Long operatorId, int expectedTransferStatus, int expectedAssetStatus) {
        if (id == null) {
            return R.fail("调拨单ID不能为空");
        }
        if (operatorId == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetTransfer transfer = assetTransferMapper.selectById(id);
        if (transfer == null) {
            return R.fail("调拨单不存在");
        }
        if (!Integer.valueOf(expectedTransferStatus).equals(transfer.getStatus())) {
            return R.fail("调拨单状态不正确");
        }

        AssetInfo asset = assetInfoMapper.selectById(transfer.getAssetId());
        if (asset == null) {
            return R.fail("关联资产不存在");
        }
        if (!Integer.valueOf(expectedAssetStatus).equals(asset.getStatus())) {
            return R.fail("关联资产状态不正确");
        }

        return R.ok(new TransferContext(transfer, asset));
    }

    private void writeTransferFlowLog(AssetTransfer transfer, int fromStatus, int toStatus,
                                      Long operatorId, LocalDateTime operateTime, String remark) {
        AssetFlowLog flowLog = new AssetFlowLog();
        flowLog.setAssetId(transfer.getAssetId());
        flowLog.setBillType(BILL_TYPE_TRANSFER);
        flowLog.setBillId(transfer.getId());
        flowLog.setBillNo(transfer.getBillNo());
        flowLog.setFromStatus(fromStatus);
        flowLog.setToStatus(toStatus);
        flowLog.setOperatorId(operatorId);
        flowLog.setOperateTime(operateTime);
        flowLog.setRemark(remark);
        assetFlowLogMapper.insert(flowLog);
    }

    private record TransferContext(AssetTransfer transfer, AssetInfo asset) {
    }
}
