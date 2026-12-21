package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 创建归还单请求参数
 */
@Data
public class ReturnCreateRequest {

    private Long borrowId;

    private Long returnUserId;

    private Integer conditionType;

    private String damageDesc;
}
