package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.DisposalCreateRequest;
import com.manji.universityassets.entity.AssetDisposal;

import java.math.BigDecimal;

public interface DisposalService {

    R<AssetDisposal> createDisposal(DisposalCreateRequest request);

    R<AssetDisposal> approveDisposal(Long id, Long operatorId, BigDecimal residualValue);

    R<AssetDisposal> rejectDisposal(Long id, Long operatorId);

    R<IPage<AssetDisposal>> pageDisposals(Integer page, Integer size, Integer status, Long assetId);
}
