package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.AuthUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.InventoryCheckRequest;
import com.manji.universityassets.dto.InventoryCreateRequest;
import com.manji.universityassets.entity.AssetInventory;
import com.manji.universityassets.entity.AssetInventoryDetail;
import com.manji.universityassets.service.InventoryService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping
    public R<AssetInventory> create(@RequestBody InventoryCreateRequest request) {
        return inventoryService.createInventory(request);
    }

    @GetMapping
    public R<IPage<AssetInventory>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status) {
        return inventoryService.pageInventories(page, size, status);
    }

    @GetMapping("/{id}/details")
    public R<IPage<AssetInventoryDetail>> details(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer checkResult) {
        return inventoryService.pageInventoryDetails(id, page, size, checkResult);
    }

    @PostMapping("/{id}/check")
    public R<AssetInventoryDetail> check(
            @PathVariable Long id,
            @RequestBody InventoryCheckRequest request,
            HttpServletRequest httpRequest) {
        if (request != null) {
            request.setCheckUserId(AuthUtils.getCurrentUserId(httpRequest));
        }
        return inventoryService.checkAsset(id, request);
    }

    @PostMapping("/{id}/finish")
    public R<AssetInventory> finish(@PathVariable Long id) {
        return inventoryService.finishInventory(id);
    }
}
