package com.manji.universityassets.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 创建盘点单请求参数
 */
@Data
public class InventoryCreateRequest {

    private String inventoryName;

    private Long deptId;

    private LocalDate startDate;

    private LocalDate endDate;
}
