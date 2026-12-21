package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资产归还单实体（对应 asset_return 表）
 */
@Data
@TableName("asset_return")
public class AssetReturn {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long borrowId;

    private Long assetId;

    private Long returnUserId;

    private LocalDateTime returnTime;

    private Integer conditionType;

    private String damageDesc;

    private Long confirmUserId;

    private Integer status;

    @TableLogic
    private Integer deleted;
}
