package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.InventoryCheckRequest;
import com.manji.universityassets.dto.InventoryCreateRequest;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetInventory;
import com.manji.universityassets.entity.AssetInventoryDetail;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetInventoryDetailMapper;
import com.manji.universityassets.mapper.AssetInventoryMapper;
import com.manji.universityassets.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private static final int ASSET_STATUS_DISPOSED = 6;

    private static final int INVENTORY_STATUS_IN_PROGRESS = 1;
    private static final int INVENTORY_STATUS_FINISHED = 2;

    private static final int CHECK_RESULT_UNCHECKED = 0;
    private static final int CHECK_RESULT_LOSS = 2;
    private static final List<Integer> DIFF_RESULTS = List.of(2, 3, 4, 5);

    private final AssetInventoryMapper assetInventoryMapper;
    private final AssetInventoryDetailMapper assetInventoryDetailMapper;
    private final AssetInfoMapper assetInfoMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public synchronized R<AssetInventory> createInventory(InventoryCreateRequest request) {
        if (request == null || !StringUtils.hasText(request.getInventoryName())) {
            return R.fail("盘点名称不能为空");
        }
        if (request.getStartDate() == null) {
            return R.fail("开始日期不能为空");
        }

        List<AssetInfo> assets = assetInfoMapper.selectList(
                new LambdaQueryWrapper<AssetInfo>()
                        .ne(AssetInfo::getStatus, ASSET_STATUS_DISPOSED)
                        .eq(request.getDeptId() != null, AssetInfo::getDeptId, request.getDeptId())
        );

        AssetInventory inventory = new AssetInventory();
        inventory.setBillNo(BillCodeUtils.nextDailyCode("PD", assetInventoryMapper::selectMaxBillNoByPrefix));
        inventory.setInventoryName(request.getInventoryName().trim());
        inventory.setDeptId(request.getDeptId());
        inventory.setStartDate(request.getStartDate());
        inventory.setEndDate(request.getEndDate());
        inventory.setTotalCount(assets.size());
        inventory.setCheckedCount(0);
        inventory.setDiffCount(0);
        inventory.setStatus(INVENTORY_STATUS_IN_PROGRESS);
        inventory.setDeleted(0);
        assetInventoryMapper.insert(inventory);

        for (AssetInfo asset : assets) {
            AssetInventoryDetail detail = new AssetInventoryDetail();
            detail.setInventoryId(inventory.getId());
            detail.setAssetId(asset.getId());
            detail.setBookStatus(asset.getStatus());
            detail.setBookLocation(asset.getStorageLocation());
            detail.setCheckResult(CHECK_RESULT_UNCHECKED);
            detail.setDeleted(0);
            assetInventoryDetailMapper.insert(detail);
        }

        return R.ok(inventory);
    }

    @Override
    public R<IPage<AssetInventory>> pageInventories(Integer page, Integer size, Integer status) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetInventory> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetInventory> wrapper = new LambdaQueryWrapper<AssetInventory>()
                .eq(status != null, AssetInventory::getStatus, status)
                .orderByDesc(AssetInventory::getId);

        return R.ok(assetInventoryMapper.selectPage(pageParam, wrapper));
    }

    @Override
    public R<IPage<AssetInventoryDetail>> pageInventoryDetails(Long inventoryId, Integer page, Integer size, Integer checkResult) {
        if (inventoryId == null) {
            return R.fail("盘点单ID不能为空");
        }
        AssetInventory inventory = assetInventoryMapper.selectById(inventoryId);
        if (inventory == null) {
            return R.fail("盘点单不存在");
        }

        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetInventoryDetail> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetInventoryDetail> wrapper = new LambdaQueryWrapper<AssetInventoryDetail>()
                .eq(AssetInventoryDetail::getInventoryId, inventoryId)
                .eq(checkResult != null, AssetInventoryDetail::getCheckResult, checkResult)
                .orderByAsc(AssetInventoryDetail::getId);

        return R.ok(assetInventoryDetailMapper.selectPage(pageParam, wrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetInventoryDetail> checkAsset(Long inventoryId, InventoryCheckRequest request) {
        if (inventoryId == null || request == null) {
            return R.fail("参数不能为空");
        }
        if (!StringUtils.hasText(request.getAssetCode())) {
            return R.fail("资产编码不能为空");
        }
        if (request.getCheckResult() == null || request.getCheckResult() < 1 || request.getCheckResult() > 5) {
            return R.fail("盘点结果无效");
        }
        if (request.getCheckUserId() == null) {
            return R.fail("盘点人ID不能为空");
        }

        AssetInventory inventory = assetInventoryMapper.selectById(inventoryId);
        if (inventory == null) {
            return R.fail("盘点单不存在");
        }
        if (!Integer.valueOf(INVENTORY_STATUS_IN_PROGRESS).equals(inventory.getStatus())) {
            return R.fail("盘点单不是盘点中状态");
        }

        AssetInfo asset = assetInfoMapper.selectOne(
                new LambdaQueryWrapper<AssetInfo>()
                        .eq(AssetInfo::getAssetCode, request.getAssetCode().trim())
        );
        if (asset == null) {
            return R.fail("资产不存在");
        }

        AssetInventoryDetail detail = assetInventoryDetailMapper.selectOne(
                new LambdaQueryWrapper<AssetInventoryDetail>()
                        .eq(AssetInventoryDetail::getInventoryId, inventoryId)
                        .eq(AssetInventoryDetail::getAssetId, asset.getId())
        );
        if (detail == null) {
            return R.fail("该资产不在本盘点单明细中");
        }

        detail.setCheckResult(request.getCheckResult());
        detail.setActualLocation(request.getActualLocation());
        detail.setCheckUserId(request.getCheckUserId());
        detail.setCheckTime(LocalDateTime.now());
        assetInventoryDetailMapper.updateById(detail);

        recalculateCounts(inventory);
        assetInventoryMapper.updateById(inventory);

        return R.ok(detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetInventory> finishInventory(Long inventoryId) {
        if (inventoryId == null) {
            return R.fail("盘点单ID不能为空");
        }
        AssetInventory inventory = assetInventoryMapper.selectById(inventoryId);
        if (inventory == null) {
            return R.fail("盘点单不存在");
        }
        if (!Integer.valueOf(INVENTORY_STATUS_IN_PROGRESS).equals(inventory.getStatus())) {
            return R.fail("盘点单不是盘点中状态");
        }

        assetInventoryDetailMapper.update(null, new LambdaUpdateWrapper<AssetInventoryDetail>()
                .eq(AssetInventoryDetail::getInventoryId, inventoryId)
                .eq(AssetInventoryDetail::getCheckResult, CHECK_RESULT_UNCHECKED)
                .set(AssetInventoryDetail::getCheckResult, CHECK_RESULT_LOSS));

        recalculateCounts(inventory);
        inventory.setStatus(INVENTORY_STATUS_FINISHED);
        assetInventoryMapper.updateById(inventory);

        return R.ok(inventory);
    }

    private void recalculateCounts(AssetInventory inventory) {
        Long checked = assetInventoryDetailMapper.selectCount(
                new LambdaQueryWrapper<AssetInventoryDetail>()
                        .eq(AssetInventoryDetail::getInventoryId, inventory.getId())
                        .ne(AssetInventoryDetail::getCheckResult, CHECK_RESULT_UNCHECKED)
        );
        Long diff = assetInventoryDetailMapper.selectCount(
                new LambdaQueryWrapper<AssetInventoryDetail>()
                        .eq(AssetInventoryDetail::getInventoryId, inventory.getId())
                        .in(AssetInventoryDetail::getCheckResult, DIFF_RESULTS)
        );
        inventory.setCheckedCount(checked != null ? checked.intValue() : 0);
        inventory.setDiffCount(diff != null ? diff.intValue() : 0);
    }
}
