package com.manji.universityassets.controller;

import com.manji.universityassets.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/public/assets")
@RequiredArgsConstructor
public class PublicAssetController {
    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/{code}")
    public R<Map<String, Object>> detail(@PathVariable String code) {
        List<Map<String, Object>> assets = jdbcTemplate.queryForList(
                "SELECT asset_code AS assetCode, asset_name AS assetName, spec_model AS specModel, brand, storage_location AS storageLocation, status FROM asset_info WHERE asset_code = ? AND deleted = 0", code);
        if (assets.isEmpty()) return R.ok(null);
        Map<String, Object> asset = assets.get(0);
        asset.put("flowLogs", jdbcTemplate.queryForList(
                "SELECT bill_type AS biz_type, from_status AS before_status, to_status AS after_status, remark, operate_time FROM asset_flow_log WHERE asset_id = (SELECT id FROM asset_info WHERE asset_code = ? AND deleted = 0) ORDER BY operate_time ASC", code));
        return R.ok(asset);
    }
}
