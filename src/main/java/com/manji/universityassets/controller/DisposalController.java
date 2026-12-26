package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.AuthUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.DisposalActionRequest;
import com.manji.universityassets.dto.DisposalCreateRequest;
import com.manji.universityassets.entity.AssetDisposal;
import com.manji.universityassets.service.DisposalService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/disposal")
@RequiredArgsConstructor
public class DisposalController {

    private final DisposalService disposalService;

    @PostMapping
    public R<AssetDisposal> create(@RequestBody DisposalCreateRequest request, HttpServletRequest httpRequest) {
        if (request != null) {
            request.setApplyUserId(AuthUtils.getCurrentUserId(httpRequest));
        }
        return disposalService.createDisposal(request);
    }

    @PostMapping("/{id}/approve")
    public R<AssetDisposal> approve(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) BigDecimal residualValue,
            @RequestBody(required = false) DisposalActionRequest request,
            HttpServletRequest httpRequest) {
        BigDecimal resolvedResidual = residualValue != null ? residualValue : (request != null ? request.getResidualValue() : null);
        return disposalService.approveDisposal(id, AuthUtils.getCurrentUserId(httpRequest), resolvedResidual);
    }

    @PostMapping("/{id}/reject")
    public R<AssetDisposal> reject(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) DisposalActionRequest request,
            HttpServletRequest httpRequest) {
        return disposalService.rejectDisposal(id, AuthUtils.getCurrentUserId(httpRequest));
    }

    @GetMapping
    public R<IPage<AssetDisposal>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long assetId) {
        return disposalService.pageDisposals(page, size, status, assetId);
    }
}
