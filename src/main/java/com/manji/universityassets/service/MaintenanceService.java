package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.MaintenanceCreateRequest;
import com.manji.universityassets.entity.AssetMaintenance;

import java.math.BigDecimal;

public interface MaintenanceService {

    R<AssetMaintenance> createMaintenance(MaintenanceCreateRequest request);

    R<AssetMaintenance> acceptMaintenance(Long id, Long operatorId);

    R<AssetMaintenance> finishMaintenance(Long id, Long operatorId, Integer acceptResult, BigDecimal repairCost);

    R<IPage<AssetMaintenance>> pageMaintenances(Integer page, Integer size, Integer status, Long assetId);
}
