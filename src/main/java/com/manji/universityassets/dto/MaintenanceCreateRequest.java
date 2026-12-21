package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 创建报修单请求参数
 */
@Data
public class MaintenanceCreateRequest {

    private Long assetId;

    private Long reportUserId;

    private String faultDesc;

    private Integer repairType;

    private String repairCompany;
}
