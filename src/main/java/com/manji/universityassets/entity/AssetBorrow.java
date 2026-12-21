package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 资产借用单实体（对应 asset_borrow 表）
 */
@Data
@TableName("asset_borrow")
public class AssetBorrow {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long assetId;

    private Long borrowUserId;

    private Long borrowDeptId;

    private LocalDateTime borrowTime;

    private LocalDate expectedReturnDate;

    private LocalDateTime actualReturnTime;

    private String purpose;

    private Long confirmUserId;

    private Integer status;

    @TableLogic
    private Integer deleted;
}
