package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 提交处置申请请求参数
 */
@Data
public class DisposalCreateRequest {

    private Long assetId;

    private Integer disposalType;

    private String reason;

    private Long applyUserId;
}
