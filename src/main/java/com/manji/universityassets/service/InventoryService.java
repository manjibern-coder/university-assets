package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.InventoryCheckRequest;
import com.manji.universityassets.dto.InventoryCreateRequest;
import com.manji.universityassets.entity.AssetInventory;
import com.manji.universityassets.entity.AssetInventoryDetail;

public interface InventoryService {

    R<AssetInventory> createInventory(InventoryCreateRequest request);

    R<IPage<AssetInventory>> pageInventories(Integer page, Integer size, Integer status);

    R<IPage<AssetInventoryDetail>> pageInventoryDetails(Long inventoryId, Integer page, Integer size, Integer checkResult);

    R<AssetInventoryDetail> checkAsset(Long inventoryId, InventoryCheckRequest request);

    R<AssetInventory> finishInventory(Long inventoryId);
}
