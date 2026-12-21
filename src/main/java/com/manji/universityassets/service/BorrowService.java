package com.manji.universityassets.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.BorrowCreateRequest;
import com.manji.universityassets.entity.AssetBorrow;

public interface BorrowService {

    R<AssetBorrow> createBorrow(BorrowCreateRequest request);

    R<AssetBorrow> confirmBorrow(Long id, Long operatorId);

    R<IPage<AssetBorrow>> pageBorrows(Integer page, Integer size, Integer status, Long borrowUserId);
}
