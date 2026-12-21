package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 资产维修单实体（对应 asset_maintenance 表）
 */
@Data
@TableName("asset_maintenance")
public class AssetMaintenance {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long assetId;

    private Long reportUserId;

    private LocalDateTime reportTime;

    private String faultDesc;

    private Integer repairType;

    private String repairCompany;

    private BigDecimal repairCost;

    private LocalDateTime finishTime;

    private Long acceptUserId;

    private Integer acceptResult;

    private Integer status;

    @TableLogic
    private Integer deleted;
}
