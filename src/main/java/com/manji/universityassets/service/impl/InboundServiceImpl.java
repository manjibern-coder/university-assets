package com.manji.universityassets.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manji.universityassets.common.BillCodeUtils;
import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.InboundCreateRequest;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInbound;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInboundMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.InboundService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class InboundServiceImpl implements InboundService {

    private static final int ASSET_STATUS_PENDING_STORAGE = 0;
    private static final int ASSET_STATUS_IDLE = 1;
    private static final int INBOUND_STATUS_PENDING_ACCEPT = 0;
    private static final int INBOUND_STATUS_ACCEPTED = 1;
    private static final String BILL_TYPE_INBOUND = "INBOUND";

    private final AssetInboundMapper assetInboundMapper;
    private final AssetInfoMapper assetInfoMapper;
    private final AssetFlowLogMapper assetFlowLogMapper;

    @Override
    public synchronized R<AssetInbound> createInbound(InboundCreateRequest request) {
        if (request == null || request.getAssetId() == null) {
            return R.fail("资产ID不能为空");
        }
        if (request.getOperatorId() == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetInfo asset = assetInfoMapper.selectById(request.getAssetId());
        if (asset == null) {
            return R.fail("资产不存在");
        }
        if (!Integer.valueOf(ASSET_STATUS_PENDING_STORAGE).equals(asset.getStatus())) {
            return R.fail("仅待入库状态的资产可创建入库单");
        }

        AssetInbound inbound = new AssetInbound();
        inbound.setBillNo(BillCodeUtils.nextDailyCode("RK", assetInboundMapper::selectMaxBillNoByPrefix));
        inbound.setAssetId(request.getAssetId());
        inbound.setSourceType(request.getSourceType() != null ? request.getSourceType() : 1);
        inbound.setInvoiceNo(request.getInvoiceNo());
        inbound.setStatus(INBOUND_STATUS_PENDING_ACCEPT);
        inbound.setRemark(request.getRemark());
        inbound.setDeleted(0);

        assetInboundMapper.insert(inbound);
        return R.ok(inbound);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<AssetInbound> acceptInbound(Long id, Long operatorId) {
        if (id == null) {
            return R.fail("入库单ID不能为空");
        }
        if (operatorId == null) {
            return R.fail("操作人ID不能为空");
        }

        AssetInbound inbound = assetInboundMapper.selectById(id);
        if (inbound == null) {
            return R.fail("入库单不存在");
        }
        if (!Integer.valueOf(INBOUND_STATUS_PENDING_ACCEPT).equals(inbound.getStatus())) {
            return R.fail("入库单状态不是待验收");
        }

        AssetInfo asset = assetInfoMapper.selectById(inbound.getAssetId());
        if (asset == null) {
            return R.fail("关联资产不存在");
        }
        if (!Integer.valueOf(ASSET_STATUS_PENDING_STORAGE).equals(asset.getStatus())) {
            return R.fail("关联资产状态不是待入库");
        }

        LocalDateTime now = LocalDateTime.now();

        inbound.setStatus(INBOUND_STATUS_ACCEPTED);
        inbound.setAcceptUserId(operatorId);
        inbound.setAcceptTime(now);
        assetInboundMapper.updateById(inbound);

        asset.setStatus(ASSET_STATUS_IDLE);
        assetInfoMapper.updateById(asset);

        AssetFlowLog flowLog = new AssetFlowLog();
        flowLog.setAssetId(asset.getId());
        flowLog.setBillType(BILL_TYPE_INBOUND);
        flowLog.setBillId(inbound.getId());
        flowLog.setBillNo(inbound.getBillNo());
        flowLog.setFromStatus(ASSET_STATUS_PENDING_STORAGE);
        flowLog.setToStatus(ASSET_STATUS_IDLE);
        flowLog.setOperatorId(operatorId);
        flowLog.setOperateTime(now);
        flowLog.setRemark("入库验收通过");
        assetFlowLogMapper.insert(flowLog);

        return R.ok(inbound);
    }

    @Override
    public R<IPage<AssetInbound>> pageInbounds(Integer page, Integer size, Integer status) {
        long current = (page == null || page < 1) ? 1L : page;
        long pageSize = (size == null || size < 1) ? 10L : size;

        Page<AssetInbound> pageParam = new Page<>(current, pageSize);
        LambdaQueryWrapper<AssetInbound> wrapper = new LambdaQueryWrapper<AssetInbound>()
                .eq(status != null, AssetInbound::getStatus, status)
                .orderByDesc(AssetInbound::getId);

        IPage<AssetInbound> result = assetInboundMapper.selectPage(pageParam, wrapper);
        return R.ok(result);
    }
}
