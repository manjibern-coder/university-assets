package com.manji.universityassets.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 创建借用单请求参数
 */
@Data
public class BorrowCreateRequest {

    private Long assetId;

    private Long borrowUserId;

    private Long borrowDeptId;

    private LocalDate expectedReturnDate;

    private String purpose;
}
