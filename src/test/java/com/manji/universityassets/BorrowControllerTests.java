package com.manji.universityassets;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.manji.universityassets.controller.BorrowController;
import com.manji.universityassets.dto.BorrowConfirmRequest;
import com.manji.universityassets.dto.BorrowCreateRequest;
import com.manji.universityassets.entity.AssetBorrow;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetBorrowMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.impl.BorrowServiceImpl;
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
class BorrowControllerTests {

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
        objectMapper = new ObjectMapper().findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        BorrowServiceImpl borrowService = new BorrowServiceImpl(assetBorrowMapper, assetInfoMapper, assetFlowLogMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new BorrowController(borrowService)).build();
    }

    @Test
    void createBorrowSuccess() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);

        String prefix = "JY" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetBorrowMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0002");
        when(assetBorrowMapper.insert(any(AssetBorrow.class))).thenReturn(1);

        BorrowCreateRequest req = new BorrowCreateRequest();
        req.setAssetId(10L);
        req.setBorrowUserId(5L);
        req.setBorrowDeptId(3L);
        req.setExpectedReturnDate(LocalDate.now().plusDays(7));
        req.setPurpose("实验测试使用");

        mockMvc.perform(post("/api/borrow")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0003"))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.borrowTime").isNotEmpty());
    }

    @Test
    void createBorrowFailsWhenAssetNotIdle() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(2);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);

        BorrowCreateRequest req = new BorrowCreateRequest();
        req.setAssetId(10L);
        req.setBorrowUserId(5L);
        req.setBorrowDeptId(3L);
        req.setExpectedReturnDate(LocalDate.now().plusDays(7));

        mockMvc.perform(post("/api/borrow")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("资产不可借"));

        verify(assetBorrowMapper, never()).insert(any(AssetBorrow.class));
    }

    @Test
    void confirmBorrowSuccessUpdatesBorrowAssetAndFlowLog() throws Exception {
        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(6L);
        borrow.setBillNo("JY202612140001");
        borrow.setAssetId(10L);
        borrow.setBorrowUserId(5L);
        borrow.setBorrowDeptId(3L);
        borrow.setStatus(0);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);

        when(assetBorrowMapper.selectById(6L)).thenReturn(borrow);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetBorrowMapper.updateById(any(AssetBorrow.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        BorrowConfirmRequest req = new BorrowConfirmRequest();
        req.setOperatorId(9L);

        mockMvc.perform(post("/api/borrow/6/confirm")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.confirmUserId").value(9));

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(2, assetCaptor.getValue().getStatus());
        assertEquals(3L, assetCaptor.getValue().getCurrentDeptId());
        assertEquals(5L, assetCaptor.getValue().getCurrentUserId());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        AssetFlowLog flowLog = logCaptor.getValue();
        assertEquals(10L, flowLog.getAssetId());
        assertEquals("BORROW", flowLog.getBillType());
        assertEquals(6L, flowLog.getBillId());
        assertEquals("JY202612140001", flowLog.getBillNo());
        assertEquals(1, flowLog.getFromStatus());
        assertEquals(2, flowLog.getToStatus());
        assertEquals(9L, flowLog.getOperatorId());
        assertNotNull(flowLog.getOperateTime());
    }

    @Test
    void pageBorrowsSuccess() throws Exception {
        AssetBorrow borrow = new AssetBorrow();
        borrow.setId(1L);
        borrow.setBillNo("JY202602180001");
        borrow.setStatus(1);
        borrow.setBorrowUserId(5L);

        Page<AssetBorrow> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(borrow));

        when(assetBorrowMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/borrow")
                        .param("page", "1")
                        .param("size", "10")
                        .param("status", "1")
                        .param("borrowUserId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].billNo").value("JY202602180001"));
    }
}
