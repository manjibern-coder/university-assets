package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.BorrowConfirmRequest;
import com.manji.universityassets.dto.BorrowCreateRequest;
import com.manji.universityassets.entity.AssetBorrow;
import com.manji.universityassets.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/borrow")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;

    @PostMapping
    public R<AssetBorrow> create(@RequestBody BorrowCreateRequest request) {
        return borrowService.createBorrow(request);
    }

    @PostMapping("/{id}/confirm")
    public R<AssetBorrow> confirm(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) BorrowConfirmRequest request) {
        Long resolvedOperatorId = operatorId != null ? operatorId : (request != null ? request.getOperatorId() : null);
        return borrowService.confirmBorrow(id, resolvedOperatorId);
    }

    @GetMapping
    public R<IPage<AssetBorrow>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long borrowUserId) {
        return borrowService.pageBorrows(page, size, status, borrowUserId);
    }
}
