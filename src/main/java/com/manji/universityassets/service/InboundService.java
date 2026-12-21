package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.InboundCreateRequest;
import com.manji.universityassets.entity.AssetInbound;

public interface InboundService {

    R<AssetInbound> createInbound(InboundCreateRequest request);

    R<AssetInbound> acceptInbound(Long id, Long operatorId);

    R<IPage<AssetInbound>> pageInbounds(Integer page, Integer size, Integer status);
}
