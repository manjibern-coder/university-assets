package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 创建调拨单请求参数
 */
@Data
public class TransferCreateRequest {

    private Long assetId;

    private Long toDeptId;

    private Long applyUserId;

    private String reason;
}
