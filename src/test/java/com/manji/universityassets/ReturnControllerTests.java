package com.manji.universityassets;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.manji.universityassets.controller.ReturnController;
import com.manji.universityassets.dto.ReturnConfirmRequest;
import com.manji.universityassets.dto.ReturnCreateRequest;
import com.manji.universityassets.entity.AssetBorrow;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetReturn;
import com.manji.universityassets.mapper.AssetBorrowMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetReturnMapper;
import com.manji.universityassets.service.impl.ReturnServiceImpl;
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
class ReturnControllerTests {

    @Mock
    private AssetReturnMapper assetReturnMapper;

    @Mock
    private AssetBorrowMapper assetBorrowMapper;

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
        ReturnServiceImpl returnService = new ReturnServiceImpl(
                assetReturnMapper, assetBorrowMapper, assetInfoMapper, assetFlowLogMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new ReturnController(returnService)).build();
    }

    @Test
    void createReturnSuccess() throws Exception {
        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setAssetId(10L);
        borrow.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(2);

        String prefix = "GH" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetReturnMapper.selectCount(any())).thenReturn(0L);
        when(assetReturnMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0001");
        when(assetReturnMapper.insert(any(AssetReturn.class))).thenReturn(1);

        ReturnCreateRequest req = new ReturnCreateRequest();
        req.setBorrowId(6L);
        req.setReturnUserId(5L);
        req.setConditionType(1);

        mockMvc.perform(post("/api/return")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0002"))
                .andExpect(jsonPath("$.data.assetId").value(10))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.returnTime").isNotEmpty());

        verify(assetInfoMapper, never()).updateById(any(AssetInfo.class));
        verify(assetInfoMapper, never()).update(any(), any());
    }

    @Test
    void createReturnFailsWhenBorrowNotBorrowing() throws Exception {
        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setStatus(2);
        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);

        ReturnCreateRequest req = new ReturnCreateRequest();
        req.setBorrowId(6L);
        req.setReturnUserId(5L);
        req.setConditionType(1);

        mockMvc.perform(post("/api/return")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(assetReturnMapper, never()).insert(any(AssetReturn.class));
    }

    @Test
    void createReturnFailsWhenAssetNotInUse() throws Exception {
        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setAssetId(10L);
        borrow.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);

        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);

        ReturnCreateRequest req = new ReturnCreateRequest();
        req.setBorrowId(6L);
        req.setReturnUserId(5L);
        req.setConditionType(1);

        mockMvc.perform(post("/api/return")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(assetReturnMapper, never()).insert(any(AssetReturn.class));
    }

    @Test
    void createReturnFailsWhenPendingReturnExists() throws Exception {
        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setAssetId(10L);
        borrow.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(2);

        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetReturnMapper.selectCount(any())).thenReturn(1L);

        ReturnCreateRequest req = new ReturnCreateRequest();
        req.setBorrowId(6L);
        req.setReturnUserId(5L);
        req.setConditionType(1);

        mockMvc.perform(post("/api/return")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(assetReturnMapper, never()).insert(any(AssetReturn.class));
    }

    @Test
    void confirmReturnIntactSetsAssetIdleAndWritesFlowLog() throws Exception {
        AssetReturn assetReturn = new AssetReturn();
        assetReturn.setId(7L);
        assetReturn.setBillNo("GH202612170001");
        assetReturn.setBorrowId(6L);
        assetReturn.setAssetId(10L);
        assetReturn.setConditionType(1);
        assetReturn.setStatus(0);

        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setAssetId(10L);
        borrow.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(2);

        when(assetReturnMapper.selectById(7L)).thenReturn(assetReturn);
        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetReturnMapper.updateById(any(AssetReturn.class))).thenReturn(1);
        when(assetBorrowMapper.updateById(any(AssetBorrow.class))).thenReturn(1);
        when(assetInfoMapper.update(isNull(), any())).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        ReturnConfirmRequest req = new ReturnConfirmRequest();
        req.setOperatorId(9L);

        mockMvc.perform(post("/api/return/7/confirm")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.confirmUserId").value(9));

        ArgumentCaptor<AssetBorrow> borrowCaptor = ArgumentCaptor.forClass(AssetBorrow.class);
        verify(assetBorrowMapper).updateById(borrowCaptor.capture());
        assertEquals(2, borrowCaptor.getValue().getStatus());
        assertNotNull(borrowCaptor.getValue().getActualReturnTime());

        verify(assetInfoMapper).update(isNull(), any());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        AssetFlowLog log = logCaptor.getValue();
        assertEquals(10L, log.getAssetId());
        assertEquals("RETURN", log.getBillType());
        assertEquals(7L, log.getBillId());
        assertEquals("GH202612170001", log.getBillNo());
        assertEquals(2, log.getFromStatus());
        assertEquals(1, log.getToStatus());
        assertEquals(9L, log.getOperatorId());
        assertNotNull(log.getOperateTime());
        assertTrue(log.getRemark().contains("完好"));
    }

    @Test
    void confirmReturnDamagedAlsoSetsAssetIdleAndWritesFlowLog() throws Exception {
        AssetReturn assetReturn = new AssetReturn();
        assetReturn.setId(8L);
        assetReturn.setBillNo("GH202612170002");
        assetReturn.setBorrowId(6L);
        assetReturn.setAssetId(10L);
        assetReturn.setConditionType(2);
        assetReturn.setDamageDesc("屏幕有划痕");
        assetReturn.setStatus(0);

        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setAssetId(10L);
        borrow.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(2);

        when(assetReturnMapper.selectById(8L)).thenReturn(assetReturn);
        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetReturnMapper.updateById(any(AssetReturn.class))).thenReturn(1);
        when(assetBorrowMapper.updateById(any(AssetBorrow.class))).thenReturn(1);
        when(assetInfoMapper.update(isNull(), any())).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        ReturnConfirmRequest req = new ReturnConfirmRequest();
        req.setOperatorId(9L);

        mockMvc.perform(post("/api/return/8/confirm")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1));

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals(2, logCaptor.getValue().getFromStatus());
        assertEquals(1, logCaptor.getValue().getToStatus());
        assertTrue(logCaptor.getValue().getRemark().contains("轻微损坏"));
    }

    @Test
    void pageReturnsSuccess() throws Exception {
        AssetReturn assetReturn = new AssetReturn();
        assetReturn.setId(1L);
        assetReturn.setBillNo("GH202612140001");
        assetReturn.setStatus(1);

        Page<AssetReturn> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(assetReturn));

        when(assetReturnMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/return")
                        .param("page", "1")
                        .param("size", "10")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].billNo").value("GH202612140001"));
    }
}
