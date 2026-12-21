package com.manji.universityassets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.manji.universityassets.entity.AssetFlowLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 资产流转日志 Mapper
 */
@Mapper
public interface AssetFlowLogMapper extends BaseMapper<AssetFlowLog> {
}
