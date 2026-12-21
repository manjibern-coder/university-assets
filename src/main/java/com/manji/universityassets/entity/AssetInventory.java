package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

/**
 * 资产盘点单实体（对应 asset_inventory 表）
 */
@Data
@TableName("asset_inventory")
public class AssetInventory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private String inventoryName;

    private Long deptId;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer totalCount;

    private Integer checkedCount;

    private Integer diffCount;

    private Integer status;

    @TableLogic
    private Integer deleted;
}
