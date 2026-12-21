package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 资产处置单实体（对应 asset_disposal 表）
 */
@Data
@TableName("asset_disposal")
public class AssetDisposal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long assetId;

    private Integer disposalType;

    private String reason;

    private Long applyUserId;

    private LocalDateTime applyTime;

    private Long deptApproveUserId;

    private LocalDateTime deptApproveTime;

    private Long assetApproveUserId;

    private LocalDateTime assetApproveTime;

    private Long schoolApproveUserId;

    private LocalDateTime schoolApproveTime;

    private BigDecimal residualValue;

    private Integer status;

    @TableLogic
    private Integer deleted;
}
