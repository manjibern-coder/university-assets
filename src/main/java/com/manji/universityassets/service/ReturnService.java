package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.ReturnCreateRequest;
import com.manji.universityassets.entity.AssetReturn;

public interface ReturnService {

    R<AssetReturn> createReturn(ReturnCreateRequest request);

    R<AssetReturn> confirmReturn(Long id, Long operatorId);

    R<IPage<AssetReturn>> pageReturns(Integer page, Integer size, Integer status);
}
