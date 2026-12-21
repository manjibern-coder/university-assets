package com.manji.universityassets.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资产流转日志实体（对应 asset_flow_log 表，只增不改）
 */
@Data
@TableName("asset_flow_log")
public class AssetFlowLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long assetId;

    private String billType;

    private Long billId;

    private String billNo;

    private Integer fromStatus;

    private Integer toStatus;

    private Long operatorId;

    private LocalDateTime operateTime;

    private String remark;
}
