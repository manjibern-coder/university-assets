package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 逐件盘点请求参数
 */
@Data
public class InventoryCheckRequest {

    private String assetCode;

    private Integer checkResult;

    private String actualLocation;

    private Long checkUserId;
}
