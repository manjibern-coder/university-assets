package com.manji.universityassets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.manji.universityassets.entity.AssetInbound;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 资产入库单 Mapper
 */
@Mapper
public interface AssetInboundMapper extends BaseMapper<AssetInbound> {

    /**
     * 查询指定前缀下最大的入库单号（包含逻辑删除记录，避免唯一索引冲突）
     */
    @Select("SELECT bill_no FROM asset_inbound WHERE bill_no LIKE CONCAT(#{prefix}, '%') ORDER BY bill_no DESC LIMIT 1")
    String selectMaxBillNoByPrefix(@Param("prefix") String prefix);
}
