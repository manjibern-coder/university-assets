package com.manji.universityassets;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manji.universityassets.controller.InboundController;
import com.manji.universityassets.dto.InboundAcceptRequest;
import com.manji.universityassets.dto.InboundCreateRequest;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInbound;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInboundMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.impl.InboundServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InboundControllerTests {

    @Mock
    private AssetInboundMapper assetInboundMapper;

    @Mock
    private AssetInfoMapper assetInfoMapper;

    @Mock
    private AssetFlowLogMapper assetFlowLogMapper;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        InboundServiceImpl inboundService = new InboundServiceImpl(assetInboundMapper, assetInfoMapper, assetFlowLogMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new InboundController(inboundService)).build();
    }

    @Test
    void createInboundSuccess() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(0);

        String prefix = "RK" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetInboundMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0003");
        when(assetInboundMapper.insert(any(AssetInbound.class))).thenReturn(1);

        InboundCreateRequest req = new InboundCreateRequest();
        req.setAssetId(10L);
        req.setSourceType(1);
        req.setInvoiceNo("INV-2026-001");
        req.setOperatorId(1L);

        mockMvc.perform(post("/api/inbound")
                        .requestAttr("userId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0004"))
                .andExpect(jsonPath("$.data.assetId").value(10))
                .andExpect(jsonPath("$.data.status").value(0));
    }

    @Test
    void createInboundFailsWhenAssetNotPending() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);

        InboundCreateRequest req = new InboundCreateRequest();
        req.setAssetId(10L);
        req.setSourceType(1);
        req.setOperatorId(1L);

        mockMvc.perform(post("/api/inbound")
                        .requestAttr("userId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(assetInboundMapper, never()).insert(any(AssetInbound.class));
    }

    @Test
    void acceptInboundSuccessUpdatesInboundAssetAndFlowLog() throws Exception {
        AssetInbound inbound = new AssetInbound();
        inbound.setId(5L);
        inbound.setBillNo("RK202612140001");
        inbound.setAssetId(10L);
        inbound.setStatus(0);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(0);

        when(assetInboundMapper.selectById(5L)).thenReturn(inbound);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetInboundMapper.updateById(any(AssetInbound.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        InboundAcceptRequest req = new InboundAcceptRequest();
        req.setOperatorId(8L);

        mockMvc.perform(post("/api/inbound/5/accept")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.acceptUserId").value(8))
                .andExpect(jsonPath("$.data.acceptTime").isNotEmpty());

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(1, assetCaptor.getValue().getStatus());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        AssetFlowLog flowLog = logCaptor.getValue();
        assertEquals(10L, flowLog.getAssetId());
        assertEquals("INBOUND", flowLog.getBillType());
        assertEquals(5L, flowLog.getBillId());
        assertEquals("RK202612140001", flowLog.getBillNo());
        assertEquals(0, flowLog.getFromStatus());
        assertEquals(1, flowLog.getToStatus());
        assertEquals(8L, flowLog.getOperatorId());
        assertNotNull(flowLog.getOperateTime());
    }

    @Test
    void pageInboundsSuccess() throws Exception {
        AssetInbound inbound = new AssetInbound();
        inbound.setId(1L);
        inbound.setBillNo("RK202611220001");
        inbound.setStatus(1);

        Page<AssetInbound> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(inbound));

        when(assetInboundMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/inbound")
                        .param("page", "1")
                        .param("size", "10")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].billNo").value("RK202611220001"));
    }
}
