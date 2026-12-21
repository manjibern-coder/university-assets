package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.BorrowCreateRequest;
import com.manji.universityassets.entity.AssetBorrow;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetBorrowMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BorrowServiceImpl implements BorrowService {

    private static final int ASSET_STATUS_IDLE = 1;
    private static final int ASSET_STATUS_IN_USE = 2;
    private static final int BORROW_STATUS_PENDING_CONFIRM = 0;
    private static final int BORROW_STATUS_BORROWING = 1;
    private static final String BILL_TYPE_BORROW = "BORROW";

    private final AssetBorrowMapper assetBorrowMapper;
    private final AssetInfoMapper assetInfoMapper;
    private final AssetFlowLogMapper assetFlowLogMapper;

    @Override
    public synchronized R<AssetBorrow> createBorrow(BorrowCreateRequest request) {
        if (request == null || request.getAssetId() == null) {
            return R.fail("资产ID不能为空");
        }
        if (request.getBorrowUserId() == null) {
            return R.fail("借用人ID不能为空");
        }
        if (request.getBorrowDeptId() == null) {
            return R.fail("借用部门ID不能为空");
        }
        if (request.getExpectedReturnDate() == null) {
            return R.fail("预计归还日期不能为空");
        }

        AssetInfo asset = assetInfoMapper.selectById(request.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_IDLE).equals(asset.getStatus())) {
            return R.fail("资产不可借");
        }

        AssetBorrow borrow = new AssetBorrow();
        borrow.setBillNo(BillCodeUtils.nextDailyCode("JY", assetBorrowMapper::selectMaxBillNoByPrefix));
        borrow.setAssetId(request.getAssetId());
        borrow.setBorrowUserId(request.getBorrowUserId());
        borrow.setBorrowDeptId(request.getBorrowDeptId());
        borrow.setBorrowTime(LocalDateTime.now());
        borrow.setExpectedReturnDate(request.getExpectedReturnDate());
        borrow.setPurpose(request.getPurpose());
        borrow.setStatus(BORROW_STATUS_PENDING_CONFIRM);
        borrow.setDeleted(0);

        assetBorrowMapper.insert(borrow);
        return R.ok(borrow);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetBorrow> confirmBorrow(Long id, Long operatorId) {
        if (id == null) {
            return R.fail("借用单ID不能为空");
        }
        if (operatorId == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetBorrow borrow = assetBorrowMapper.selectById(id);
        if (borrow == null) {
            return R.fail("借用单不存在");
        }
        if (!Integer.valueOf(BORROW_STATUS_PENDING_CONFIRM).equals(borrow.getStatus())) {
            return R.fail("借用单状态不是待确认");
        }

        AssetInfo asset = assetInfoMapper.selectById(borrow.getAssetId());
        if (asset == null || !Integer.valueOf(ASSET_STATUS_IDLE).equals(asset.getStatus())) {
            return R.fail("资产不可借");
        }

        borrow.setStatus(BORROW_STATUS_BORROWING);
        borrow.setConfirmUserId(operatorId);
        assetBorrowMapper.updateById(borrow);

        asset.setStatus(ASSET_STATUS_IN_USE);
        asset.setCurrentDeptId(borrow.getBorrowDeptId());
        asset.setCurrentUserId(borrow.getBorrowUserId());
        assetInfoMapper.updateById(asset);

        AssetFlowLog flowLog = new AssetFlowLog();
        flowLog.setAssetId(asset.getId());
        flowLog.setBillType(BILL_TYPE_BORROW);
        flowLog.setBillId(borrow.getId());
        flowLog.setBillNo(borrow.getBillNo());
        flowLog.setFromStatus(ASSET_STATUS_IDLE);
        flowLog.setToStatus(ASSET_STATUS_IN_USE);
        flowLog.setOperatorId(operatorId);
        flowLog.setOperateTime(LocalDateTime.now());
        flowLog.setRemark("借出确认");
        assetFlowLogMapper.insert(flowLog);

        return R.ok(borrow);
    }

    @Override
    public R<IPage<AssetBorrow>> pageBorrows(Integer page, Integer size, Integer status, Long borrowUserId) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetBorrow> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetBorrow> wrapper = new LambdaQueryWrapper<AssetBorrow>()
                .eq(status != null, AssetBorrow::getStatus, status)
                .eq(borrowUserId != null, AssetBorrow::getBorrowUserId, borrowUserId)
                .orderByDesc(AssetBorrow::getId);

        IPage<AssetBorrow> result = assetBorrowMapper.selectPage(pageParam, wrapper);
        return R.ok(result);
    }
}
