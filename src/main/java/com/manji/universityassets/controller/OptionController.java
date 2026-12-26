package com.manji.universityassets.controller;

import com.manji.universityassets.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OptionController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/departments")
    public R<List<Map<String, Object>>> departments() {
        return R.ok(jdbcTemplate.queryForList("SELECT id, dept_name AS deptName FROM sys_dept WHERE deleted = 0 ORDER BY id"));
    }

    @GetMapping("/categories")
    public R<List<Map<String, Object>>> categories() {
        return R.ok(jdbcTemplate.queryForList("SELECT id, category_name AS categoryName FROM asset_category WHERE deleted = 0 ORDER BY id"));
    }

    @GetMapping("/users")
    public R<List<Map<String, Object>>> users() {
        return R.ok(jdbcTemplate.queryForList("SELECT id, username, real_name AS realName, dept_id AS deptId FROM sys_user WHERE deleted = 0 AND status = 1 ORDER BY id"));
    }

    @GetMapping("/assets/{id}/flow-logs")
    public R<List<Map<String, Object>>> flowLogs(@PathVariable Long id) {
        return R.ok(jdbcTemplate.queryForList(
                "SELECT * FROM asset_flow_log WHERE asset_id = ? ORDER BY operate_time ASC", id));
    }
}
