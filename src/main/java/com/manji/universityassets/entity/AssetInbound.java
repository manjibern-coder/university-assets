package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资产入库单实体（对应 asset_inbound 表）
 */
@Data
@TableName("asset_inbound")
public class AssetInbound {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long assetId;

    private Integer sourceType;

    private String invoiceNo;

    private Long acceptUserId;

    private LocalDateTime acceptTime;

    private Integer status;

    private String remark;

    @TableLogic
    private Integer deleted;
}
