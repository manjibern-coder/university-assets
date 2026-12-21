package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资产盘点明细实体（对应 asset_inventory_detail 表）
 */
@Data
@TableName("asset_inventory_detail")
public class AssetInventoryDetail {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long inventoryId;

    private Long assetId;

    private Integer bookStatus;

    private String bookLocation;

    private Integer checkResult;

    private String actualLocation;

    private Long checkUserId;

    private LocalDateTime checkTime;

    private String handleResult;

    @TableLogic
    private Integer deleted;
}
