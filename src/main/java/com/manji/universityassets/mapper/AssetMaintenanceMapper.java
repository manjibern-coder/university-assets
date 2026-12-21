package com.manji.universityassets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.manji.universityassets.entity.AssetMaintenance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 资产维修单 Mapper
 */
@Mapper
public interface AssetMaintenanceMapper extends BaseMapper<AssetMaintenance> {

    /**
     * 查询指定前缀下最大的维修单号（包含逻辑删除记录，避免唯一索引冲突）
     */
    @Select("SELECT bill_no FROM asset_maintenance WHERE bill_no LIKE CONCAT(#{prefix}, '%') ORDER BY bill_no DESC LIMIT 1")
    String selectMaxBillNoByPrefix(@Param("prefix") String prefix);
}
