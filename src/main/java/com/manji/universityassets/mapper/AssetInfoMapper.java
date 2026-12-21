package com.manji.universityassets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.manji.universityassets.entity.AssetInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 资产台账 Mapper
 */
@Mapper
public interface AssetInfoMapper extends BaseMapper<AssetInfo> {

    /**
     * 查询指定前缀下最大的资产编码（包含逻辑删除记录，避免唯一索引冲突）
     */
    @Select("SELECT asset_code FROM asset_info WHERE asset_code LIKE CONCAT(#{prefix}, '%') ORDER BY asset_code DESC LIMIT 1")
    String selectMaxAssetCodeByPrefix(@Param("prefix") String prefix);
}
