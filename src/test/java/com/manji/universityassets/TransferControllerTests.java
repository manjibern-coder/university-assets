package com.manji.universityassets;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.manji.universityassets.controller.TransferController;
import com.manji.universityassets.dto.TransferActionRequest;
import com.manji.universityassets.dto.TransferCreateRequest;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetTransfer;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetTransferMapper;
import com.manji.universityassets.service.impl.TransferServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransferControllerTests {

    @Mock
    private AssetTransferMapper assetTransferMapper;

    @Mock
    private AssetInfoMapper assetInfoMapper;

    @Mock
    private AssetFlowLogMapper assetFlowLogMapper;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AssetInfo.class);
        objectMapper = new ObjectMapper().findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        TransferServiceImpl transferService = new TransferServiceImpl(
                assetTransferMapper, assetInfoMapper, assetFlowLogMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new TransferController(transferService)).build();
    }

    @Test
    void createTransferSuccess() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setDeptId(2L);
        asset.setStatus(1);

        String prefix = "DB" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetTransferMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0001");
        when(assetTransferMapper.insert(any(AssetTransfer.class))).thenReturn(1);

        TransferCreateRequest req = new TransferCreateRequest();
        req.setAssetId(10L);
        req.setToDeptId(5L);
        req.setApplyUserId(1L);
        req.setReason("学院教学需要");

        mockMvc.perform(post("/api/transfer")
                        .requestAttr("userId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0002"))
                .andExpect(jsonPath("$.data.fromDeptId").value(2))
                .andExpect(jsonPath("$.data.toDeptId").value(5))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.applyTime").isNotEmpty());

        verify(assetInfoMapper, never()).updateById(any(AssetInfo.class));
    }

    @Test
    void createTransferFailsWhenSameDeptOrNotIdle() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setDeptId(2L);
        asset.setStatus(1);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);

        TransferCreateRequest req = new TransferCreateRequest();
        req.setAssetId(10L);
        req.setToDeptId(2L);
        req.setApplyUserId(1L);

        mockMvc.perform(post("/api/transfer")
                        .requestAttr("userId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(assetTransferMapper, never()).insert(any(AssetTransfer.class));
    }

    @Test
    void sendTransferSuccess() throws Exception {
        AssetTransfer transfer = new AssetTransfer();
        transfer.setId(3L);
        transfer.setBillNo("DB202612170001");
        transfer.setAssetId(10L);
        transfer.setFromDeptId(2L);
        transfer.setToDeptId(5L);
        transfer.setStatus(0);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setDeptId(2L);
        asset.setStatus(1);

        when(assetTransferMapper.selectById(3L)).thenReturn(transfer);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetTransferMapper.updateById(any(AssetTransfer.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        TransferActionRequest req = new TransferActionRequest();
        req.setOperatorId(9L);

        mockMvc.perform(post("/api/transfer/3/send")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1));

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(3, assetCaptor.getValue().getStatus());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("TRANSFER", logCaptor.getValue().getBillType());
        assertEquals(1, logCaptor.getValue().getFromStatus());
        assertEquals(3, logCaptor.getValue().getToStatus());
    }

    @Test
    void receiveTransferSuccess() throws Exception {
        AssetTransfer transfer = new AssetTransfer();
        transfer.setId(3L);
        transfer.setBillNo("DB202612170001");
        transfer.setAssetId(10L);
        transfer.setFromDeptId(2L);
        transfer.setToDeptId(5L);
        transfer.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setDeptId(2L);
        asset.setStatus(3);

        when(assetTransferMapper.selectById(3L)).thenReturn(transfer);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetTransferMapper.updateById(any(AssetTransfer.class))).thenReturn(1);
        when(assetInfoMapper.update(isNull(), any())).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        TransferActionRequest req = new TransferActionRequest();
        req.setOperatorId(8L);
        req.setStorageLocation("实验楼302");

        mockMvc.perform(post("/api/transfer/3/receive")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.receiveUserId").value(8))
                .andExpect(jsonPath("$.data.receiveTime").isNotEmpty());

        verify(assetInfoMapper).update(isNull(), any());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("TRANSFER", logCaptor.getValue().getBillType());
        assertEquals(3, logCaptor.getValue().getFromStatus());
        assertEquals(1, logCaptor.getValue().getToStatus());
        assertNotNull(logCaptor.getValue().getOperateTime());
    }

    @Test
    void rejectTransferSuccess() throws Exception {
        AssetTransfer transfer = new AssetTransfer();
        transfer.setId(3L);
        transfer.setBillNo("DB202612170001");
        transfer.setAssetId(10L);
        transfer.setFromDeptId(2L);
        transfer.setToDeptId(5L);
        transfer.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setDeptId(2L);
        asset.setStatus(3);

        when(assetTransferMapper.selectById(3L)).thenReturn(transfer);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetTransferMapper.updateById(any(AssetTransfer.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        TransferActionRequest req = new TransferActionRequest();
        req.setOperatorId(8L);

        mockMvc.perform(post("/api/transfer/3/reject")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(3));

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(1, assetCaptor.getValue().getStatus());
        assertEquals(2L, assetCaptor.getValue().getDeptId());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("TRANSFER", logCaptor.getValue().getBillType());
        assertEquals(3, logCaptor.getValue().getFromStatus());
        assertEquals(1, logCaptor.getValue().getToStatus());
        assertTrue(logCaptor.getValue().getRemark().contains("拒收退回"));
    }

    @Test
    void pageTransfersSuccess() throws Exception {
        AssetTransfer transfer = new AssetTransfer();
        transfer.setId(1L);
        transfer.setBillNo("DB202612170001");
        transfer.setStatus(1);
        transfer.setToDeptId(5L);

        Page<AssetTransfer> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(transfer));

        when(assetTransferMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/transfer")
                        .param("page", "1")
                        .param("size", "10")
                        .param("status", "1")
                        .param("toDeptId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].billNo").value("DB202612170001"));
    }
}
