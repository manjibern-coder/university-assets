package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.MaintenanceActionRequest;
import com.manji.universityassets.dto.MaintenanceCreateRequest;
import com.manji.universityassets.entity.AssetMaintenance;
import com.manji.universityassets.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    @PostMapping
    public R<AssetMaintenance> create(@RequestBody MaintenanceCreateRequest request) {
        return maintenanceService.createMaintenance(request);
    }

    @PostMapping("/{id}/accept")
    public R<AssetMaintenance> accept(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) MaintenanceActionRequest request) {
        Long resolvedOperatorId = operatorId != null ? operatorId : (request != null ? request.getOperatorId() : null);
        return maintenanceService.acceptMaintenance(id, resolvedOperatorId);
    }

    @PostMapping("/{id}/finish")
    public R<AssetMaintenance> finish(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) Integer acceptResult,
            @RequestParam(required = false) BigDecimal repairCost,
            @RequestBody(required = false) MaintenanceActionRequest request) {
        Long resolvedOperatorId = operatorId != null ? operatorId : (request != null ? request.getOperatorId() : null);
        Integer resolvedResult = acceptResult != null ? acceptResult : (request != null ? request.getAcceptResult() : null);
        BigDecimal resolvedCost = repairCost != null ? repairCost : (request != null ? request.getRepairCost() : null);
        return maintenanceService.finishMaintenance(id, resolvedOperatorId, resolvedResult, resolvedCost);
    }

    @GetMapping
    public R<IPage<AssetMaintenance>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long assetId) {
        return maintenanceService.pageMaintenances(page, size, status, assetId);
    }
}
