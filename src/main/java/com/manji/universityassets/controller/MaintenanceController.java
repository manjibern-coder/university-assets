package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.AuthUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.MaintenanceActionRequest;
import com.manji.universityassets.dto.MaintenanceCreateRequest;
import com.manji.universityassets.entity.AssetMaintenance;
import com.manji.universityassets.service.MaintenanceService;
import jakarta.servlet.http.HttpServletRequest;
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
    public R<AssetMaintenance> create(@RequestBody MaintenanceCreateRequest request, HttpServletRequest httpRequest) {
        if (request != null) {
            request.setReportUserId(AuthUtils.getCurrentUserId(httpRequest));
        }
        return maintenanceService.createMaintenance(request);
    }

    @PostMapping("/{id}/accept")
    public R<AssetMaintenance> accept(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) MaintenanceActionRequest request,
            HttpServletRequest httpRequest) {
        return maintenanceService.acceptMaintenance(id, AuthUtils.getCurrentUserId(httpRequest));
    }

    @PostMapping("/{id}/finish")
    public R<AssetMaintenance> finish(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) Integer acceptResult,
            @RequestParam(required = false) BigDecimal repairCost,
            @RequestBody(required = false) MaintenanceActionRequest request,
            HttpServletRequest httpRequest) {
        Integer resolvedResult = acceptResult != null ? acceptResult : (request != null ? request.getAcceptResult() : null);
        BigDecimal resolvedCost = repairCost != null ? repairCost : (request != null ? request.getRepairCost() : null);
        return maintenanceService.finishMaintenance(id, AuthUtils.getCurrentUserId(httpRequest), resolvedResult, resolvedCost);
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
