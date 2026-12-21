package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.entity.AssetInfo;

public interface AssetService {

    R<IPage<AssetInfo>> pageAssets(Integer page, Integer size, String assetName, Long categoryId, Integer status, Long deptId);

    R<AssetInfo> getAssetDetail(Long id);

    R<AssetInfo> createAsset(AssetInfo asset);

    R<AssetInfo> updateAsset(Long id, AssetInfo asset);
}
