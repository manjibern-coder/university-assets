package com.manji.universityassets.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 处置审批请求参数（通过 / 驳回）
 */
@Data
public class DisposalActionRequest {

    private Long operatorId;

    private BigDecimal residualValue;
}
