package com.manji.universityassets.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 维修单受理与验收请求参数
 */
@Data
public class MaintenanceActionRequest {

    private Long operatorId;

    private Integer acceptResult;

    private BigDecimal repairCost;
}
