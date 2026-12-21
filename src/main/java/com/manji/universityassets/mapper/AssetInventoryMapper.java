package com.manji.universityassets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.manji.universityassets.entity.AssetInventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 资产盘点单 Mapper
 */
@Mapper
public interface AssetInventoryMapper extends BaseMapper<AssetInventory> {

    /**
     * 查询指定前缀下最大的盘点单号（包含逻辑删除记录，避免唯一索引冲突）
     */
    @Select("SELECT bill_no FROM asset_inventory WHERE bill_no LIKE CONCAT(#{prefix}, '%') ORDER BY bill_no DESC LIMIT 1")
    String selectMaxBillNoByPrefix(@Param("prefix") String prefix);
}
