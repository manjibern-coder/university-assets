package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.TransferCreateRequest;
import com.manji.universityassets.entity.AssetTransfer;

public interface TransferService {

    R<AssetTransfer> createTransfer(TransferCreateRequest request);

    R<AssetTransfer> sendTransfer(Long id, Long operatorId);

    R<AssetTransfer> receiveTransfer(Long id, Long operatorId, String storageLocation);

    R<AssetTransfer> rejectTransfer(Long id, Long operatorId);

    R<IPage<AssetTransfer>> pageTransfers(Integer page, Integer size, Integer status, Long toDeptId);
}
