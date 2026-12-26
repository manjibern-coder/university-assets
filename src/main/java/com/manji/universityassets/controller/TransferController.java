package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.AuthUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.TransferActionRequest;
import com.manji.universityassets.dto.TransferCreateRequest;
import com.manji.universityassets.entity.AssetTransfer;
import com.manji.universityassets.service.TransferService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    public R<AssetTransfer> create(@RequestBody TransferCreateRequest request, HttpServletRequest httpRequest) {
        if (request != null) {
            request.setApplyUserId(AuthUtils.getCurrentUserId(httpRequest));
        }
        return transferService.createTransfer(request);
    }

    @PostMapping("/{id}/send")
    public R<AssetTransfer> send(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) TransferActionRequest request,
            HttpServletRequest httpRequest) {
        return transferService.sendTransfer(id, AuthUtils.getCurrentUserId(httpRequest));
    }

    @PostMapping("/{id}/receive")
    public R<AssetTransfer> receive(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String storageLocation,
            @RequestBody(required = false) TransferActionRequest request,
            HttpServletRequest httpRequest) {
        String resolvedLocation = storageLocation != null ? storageLocation : (request != null ? request.getStorageLocation() : null);
        return transferService.receiveTransfer(id, AuthUtils.getCurrentUserId(httpRequest), resolvedLocation);
    }

    @PostMapping("/{id}/reject")
    public R<AssetTransfer> reject(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) TransferActionRequest request,
            HttpServletRequest httpRequest) {
        return transferService.rejectTransfer(id, AuthUtils.getCurrentUserId(httpRequest));
    }

    @GetMapping
    public R<IPage<AssetTransfer>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long toDeptId) {
        return transferService.pageTransfers(page, size, status, toDeptId);
    }
}
