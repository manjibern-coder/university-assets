package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资产调拨单实体（对应 asset_transfer 表）
 */
@Data
@TableName("asset_transfer")
public class AssetTransfer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long assetId;

    private Long fromDeptId;

    private Long toDeptId;

    private Long applyUserId;

    private LocalDateTime applyTime;

    private Long receiveUserId;

    private LocalDateTime receiveTime;

    private String reason;

    private Integer status;

    @TableLogic
    private Integer deleted;
}
