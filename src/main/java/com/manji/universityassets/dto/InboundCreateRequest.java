package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 创建入库单请求参数
 */
@Data
public class InboundCreateRequest {

    private Long assetId;

    private Integer sourceType;

    private String invoiceNo;

    private Long operatorId;

    private String remark;
}
