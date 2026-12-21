package com.manji.universityassets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.manji.universityassets.entity.AssetDisposal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 资产处置单 Mapper
 */
@Mapper
public interface AssetDisposalMapper extends BaseMapper<AssetDisposal> {

    /**
     * 查询指定前缀下最大的处置单号（包含逻辑删除记录，避免唯一索引冲突）
     */
    @Select("SELECT bill_no FROM asset_disposal WHERE bill_no LIKE CONCAT(#{prefix}, '%') ORDER BY bill_no DESC LIMIT 1")
    String selectMaxBillNoByPrefix(@Param("prefix") String prefix);
}
