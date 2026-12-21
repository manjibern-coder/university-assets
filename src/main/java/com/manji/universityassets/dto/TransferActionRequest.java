package com.manji.universityassets.dto;

import lombok.Data;

/**
 * 调拨流转操作请求参数（发出 / 接收 / 拒收）
 */
@Data
public class TransferActionRequest {

    private Long operatorId;

    private String storageLocation;
}
