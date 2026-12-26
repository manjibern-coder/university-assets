package com.manji.universityassets;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.manji.universityassets.controller.DisposalController;
import com.manji.universityassets.dto.DisposalActionRequest;
import com.manji.universityassets.dto.DisposalCreateRequest;
import com.manji.universityassets.entity.AssetDisposal;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetDisposalMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.impl.DisposalServiceImpl;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
class DisposalControllerTests {

    @Mock
    private AssetDisposalMapper assetDisposalMapper;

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
        DisposalServiceImpl service = new DisposalServiceImpl(
                assetDisposalMapper, assetInfoMapper, assetFlowLogMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new DisposalController(service)).build();
    }

    @Test
    void createDisposalSuccess() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);

        String prefix = "CZ" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetDisposalMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0001");
        when(assetDisposalMapper.insert(any(AssetDisposal.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        DisposalCreateRequest req = new DisposalCreateRequest();
        req.setAssetId(10L);
        req.setDisposalType(1);
        req.setReason("设备老化无法使用");
        req.setApplyUserId(5L);

        mockMvc.perform(post("/api/disposal")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0002"))
                .andExpect(jsonPath("$.data.residualValue").value(0))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.applyTime").isNotEmpty());

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(5, assetCaptor.getValue().getStatus());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("DISPOSAL", logCaptor.getValue().getBillType());
        assertEquals(1, logCaptor.getValue().getFromStatus());
        assertEquals(5, logCaptor.getValue().getToStatus());
    }

    @Test
    void approveLevel1AndLevel2KeepAssetPendingAndNoFlowLog() throws Exception {
        AssetDisposal disposal = new AssetDisposal();
        disposal.setId(2L);
        disposal.setBillNo("CZ202612170001");
        disposal.setAssetId(10L);
        disposal.setStatus(0);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(5);

        when(assetDisposalMapper.selectById(2L)).thenReturn(disposal);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetDisposalMapper.updateById(any(AssetDisposal.class))).thenReturn(1);

        DisposalActionRequest req = new DisposalActionRequest();
        req.setOperatorId(7L);

        mockMvc.perform(post("/api/disposal/2/approve")
                        .requestAttr("userId", 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.deptApproveUserId").value(7));

        mockMvc.perform(post("/api/disposal/2/approve")
                        .requestAttr("userId", 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.assetApproveUserId").value(7));

        verify(assetInfoMapper, never()).updateById(any(AssetInfo.class));
        verify(assetInfoMapper, never()).update(any(), any());
        verify(assetFlowLogMapper, never()).insert(any(AssetFlowLog.class));
    }

    @Test
    void approveLevel3DisposesAssetAndWritesFlowLog() throws Exception {
        AssetDisposal disposal = new AssetDisposal();
        disposal.setId(2L);
        disposal.setBillNo("CZ202612170001");
        disposal.setAssetId(10L);
        disposal.setStatus(2);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(5);

        when(assetDisposalMapper.selectById(2L)).thenReturn(disposal);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetDisposalMapper.updateById(any(AssetDisposal.class))).thenReturn(1);
        when(assetInfoMapper.update(isNull(), any())).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        DisposalActionRequest req = new DisposalActionRequest();
        req.setOperatorId(9L);
        req.setResidualValue(new BigDecimal("200.00"));

        mockMvc.perform(post("/api/disposal/2/approve")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(3))
                .andExpect(jsonPath("$.data.schoolApproveUserId").value(9))
                .andExpect(jsonPath("$.data.residualValue").value(200.00));

        verify(assetInfoMapper).update(isNull(), any());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("DISPOSAL", logCaptor.getValue().getBillType());
        assertEquals(5, logCaptor.getValue().getFromStatus());
        assertEquals(6, logCaptor.getValue().getToStatus());
    }

    @Test
    void approveFailsWhenAlreadyApproved() throws Exception {
        AssetDisposal disposal = new AssetDisposal();
        disposal.setId(2L);
        disposal.setStatus(3);
        when(assetDisposalMapper.selectById(2L)).thenReturn(disposal);

        DisposalActionRequest req = new DisposalActionRequest();
        req.setOperatorId(9L);

        mockMvc.perform(post("/api/disposal/2/approve")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    void rejectDisposalRestoresAssetIdleAndWritesFlowLog() throws Exception {
        AssetDisposal disposal = new AssetDisposal();
        disposal.setId(2L);
        disposal.setBillNo("CZ202612170001");
        disposal.setAssetId(10L);
        disposal.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(5);

        when(assetDisposalMapper.selectById(2L)).thenReturn(disposal);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetDisposalMapper.updateById(any(AssetDisposal.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        DisposalActionRequest req = new DisposalActionRequest();
        req.setOperatorId(8L);

        mockMvc.perform(post("/api/disposal/2/reject")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(4));

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(1, assetCaptor.getValue().getStatus());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("DISPOSAL", logCaptor.getValue().getBillType());
        assertEquals(5, logCaptor.getValue().getFromStatus());
        assertEquals(1, logCaptor.getValue().getToStatus());
        assertTrue(logCaptor.getValue().getRemark().contains("二级审批"));
    }

    @Test
    void pageDisposalsSuccess() throws Exception {
        AssetDisposal disposal = new AssetDisposal();
        disposal.setId(1L);
        disposal.setBillNo("CZ202612170001");
        disposal.setAssetId(10L);
        disposal.setStatus(0);

        Page<AssetDisposal> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(disposal));
        when(assetDisposalMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/disposal")
                        .param("page", "1")
                        .param("size", "10")
                        .param("status", "0")
                        .param("assetId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].billNo").value("CZ202612170001"));
    }
}
