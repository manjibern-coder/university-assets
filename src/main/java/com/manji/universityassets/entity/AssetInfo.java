package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 资产台账实体（对应 asset_info 表）
 */
@Data
@TableName("asset_info")
public class AssetInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String assetCode;

    private String assetName;

    private Long categoryId;

    private String specModel;

    private String brand;

    private String serialNo;

    private String unit;

    private BigDecimal originalValue;

    private BigDecimal netValue;

    private LocalDate purchaseDate;

    private String supplier;

    private String storageLocation;

    private Long deptId;

    private Long currentDeptId;

    private Long currentUserId;

    private Integer status;

    private Integer isQrPrinted;

    private String remark;

    @TableLogic
    private Integer deleted;
}
