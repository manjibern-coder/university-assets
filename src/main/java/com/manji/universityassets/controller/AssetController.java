package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.service.AssetService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assets")
@RequiredArgsConstructor
public class AssetController {

    private final AssetService assetService;

    @GetMapping
    public R<IPage<AssetInfo>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) String assetName,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long deptId) {
        return assetService.pageAssets(page, size, assetName, categoryId, status, deptId);
    }

    @GetMapping("/{id}")
    public R<AssetInfo> detail(@PathVariable Long id) {
        return assetService.getAssetDetail(id);
    }

    @PostMapping
    public R<AssetInfo> create(@RequestBody AssetInfo asset) {
        return assetService.createAsset(asset);
    }

    @PutMapping("/{id}")
    public R<AssetInfo> update(@PathVariable Long id, @RequestBody AssetInfo asset) {
        return assetService.updateAsset(id, asset);
    }
}
