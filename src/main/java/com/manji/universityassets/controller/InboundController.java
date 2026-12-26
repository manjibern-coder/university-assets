package com.manji.universityassets.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.AuthUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.InboundAcceptRequest;
import com.manji.universityassets.dto.InboundCreateRequest;
import com.manji.universityassets.entity.AssetInbound;
import com.manji.universityassets.service.InboundService;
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
@RequestMapping("/api/inbound")
@RequiredArgsConstructor
public class InboundController {

    private final InboundService inboundService;

    @PostMapping
    public R<AssetInbound> create(@RequestBody InboundCreateRequest request, HttpServletRequest httpRequest) {
        if (request != null) {
            request.setOperatorId(AuthUtils.getCurrentUserId(httpRequest));
        }
        return inboundService.createInbound(request);
    }

    @PostMapping("/{id}/accept")
    public R<AssetInbound> accept(
            @PathVariable Long id,
            @RequestParam(required = false) Long operatorId,
            @RequestBody(required = false) InboundAcceptRequest request,
            HttpServletRequest httpRequest) {
        return inboundService.acceptInbound(id, AuthUtils.getCurrentUserId(httpRequest));
    }

    @GetMapping
    public R<IPage<AssetInbound>> page(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status) {
        return inboundService.pageInbounds(page, size, status);
    }
}
