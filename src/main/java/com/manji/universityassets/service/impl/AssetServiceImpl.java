package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.AssetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AssetServiceImpl implements AssetService {

    private static final int STATUS_PENDING_STORAGE = 0;

    private final AssetInfoMapper assetInfoMapper;

    @Override
    public R<IPage<AssetInfo>> pageAssets(Integer page, Integer size, String assetName, Long categoryId, Integer status, Long deptId) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetInfo> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetInfo> wrapper = new LambdaQueryWrapper<AssetInfo>()
                .like(StringUtils.hasText(assetName), AssetInfo::getAssetName, assetName == null ? null : assetName.trim())
                .eq(categoryId != null, AssetInfo::getCategoryId, categoryId)
                .eq(status != null, AssetInfo::getStatus, status)
                .eq(deptId != null, AssetInfo::getDeptId, deptId)
                .orderByDesc(AssetInfo::getId);

        IPage<AssetInfo> result = assetInfoMapper.selectPage(pageParam, wrapper);
        return R.ok(result);
    }

    @Override
    public R<AssetInfo> getAssetDetail(Long id) {
        if (id == null) {
            return R.fail("资产ID不能为空");
        }
        AssetInfo asset = assetInfoMapper.selectById(id);
        if (asset == null) {
            return R.fail("资产不存在");
        }
        return R.ok(asset);
    }

    @Override
    public synchronized R<AssetInfo> createAsset(AssetInfo asset) {
        if (asset == null) {
            return R.fail("资产信息不能为空");
        }
        if (!StringUtils.hasText(asset.getAssetName())) {
            return R.fail("资产名称不能为空");
        }
        if (asset.getCategoryId() == null) {
            return R.fail("资产分类不能为空");
        }
        if (asset.getDeptId() == null) {
            return R.fail("所属部门不能为空");
        }

        asset.setId(null);
        asset.setAssetCode(BillCodeUtils.nextDailyCode("ZC", assetInfoMapper::selectMaxAssetCodeByPrefix));
        asset.setStatus(STATUS_PENDING_STORAGE);
        if (asset.getOriginalValue() == null) {
            asset.setOriginalValue(BigDecimal.ZERO);
        }
        if (asset.getIsQrPrinted() == null) {
            asset.setIsQrPrinted(0);
        }
        asset.setDeleted(0);

        assetInfoMapper.insert(asset);
        return R.ok(asset);
    }

    @Override
    public R<AssetInfo> updateAsset(Long id, AssetInfo asset) {
        if (id == null || asset == null) {
            return R.fail("参数不能为空");
        }
        AssetInfo existing = assetInfoMapper.selectById(id);
        if (existing == null) {
            return R.fail("资产不存在");
        }

        copyEditableFields(asset, existing);
        assetInfoMapper.updateById(existing);
        return R.ok(existing);
    }

    private void copyEditableFields(AssetInfo source, AssetInfo target) {
        if (source.getAssetName() != null) {
            target.setAssetName(source.getAssetName());
        }
        if (source.getCategoryId() != null) {
            target.setCategoryId(source.getCategoryId());
        }
        if (source.getSpecModel() != null) {
            target.setSpecModel(source.getSpecModel());
        }
        if (source.getBrand() != null) {
            target.setBrand(source.getBrand());
        }
        if (source.getSerialNo() != null) {
            target.setSerialNo(source.getSerialNo());
        }
        if (source.getUnit() != null) {
            target.setUnit(source.getUnit());
        }
        if (source.getOriginalValue() != null) {
            target.setOriginalValue(source.getOriginalValue());
        }
        if (source.getNetValue() != null) {
            target.setNetValue(source.getNetValue());
        }
        if (source.getPurchaseDate() != null) {
            target.setPurchaseDate(source.getPurchaseDate());
        }
        if (source.getSupplier() != null) {
            target.setSupplier(source.getSupplier());
        }
        if (source.getStorageLocation() != null) {
            target.setStorageLocation(source.getStorageLocation());
        }
        if (source.getDeptId() != null) {
            target.setDeptId(source.getDeptId());
        }
        if (source.getCurrentDeptId() != null) {
            target.setCurrentDeptId(source.getCurrentDeptId());
        }
        if (source.getCurrentUserId() != null) {
            target.setCurrentUserId(source.getCurrentUserId());
        }
        if (source.getIsQrPrinted() != null) {
            target.setIsQrPrinted(source.getIsQrPrinted());
        }
        if (source.getRemark() != null) {
            target.setRemark(source.getRemark());
        }
    }
}
