package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.ReturnConfirmRequest;
import com.manji.universityassets.dto.ReturnCreateRequest;
import com.manji.universityassets.entity.AssetReturn;
import com.manji.universityassets.service.ReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/return")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping
    public R<AssetReturn> create(@RequestBody ReturnCreateRequest request) {
        return returnService.createReturn(request);
    }

    @PostMapping("/{id}/confirm")
    public R<AssetReturn> confirm(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) ReturnConfirmRequest request) {
        Long resolvedOperatorId = operatorId != null ? operatorId : (request != null ? request.getOperatorId() : null);
        return returnService.confirmReturn(id, resolvedOperatorId);
    }

    @GetMapping
    public R<IPage<AssetReturn>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status) {
        return returnService.pageReturns(page, size, status);
    }
}
