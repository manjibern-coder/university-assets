package com.manji.universityassets;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.manji.universityassets.controller.MaintenanceController;
import com.manji.universityassets.dto.MaintenanceActionRequest;
import com.manji.universityassets.dto.MaintenanceCreateRequest;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetMaintenance;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetMaintenanceMapper;
import com.manji.universityassets.service.impl.MaintenanceServiceImpl;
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
class MaintenanceControllerTests {

    @Mock
    private AssetMaintenanceMapper assetMaintenanceMapper;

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
        MaintenanceServiceImpl service = new MaintenanceServiceImpl(
                assetMaintenanceMapper, assetInfoMapper, assetFlowLogMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new MaintenanceController(service)).build();
    }

    @Test
    void createMaintenanceSuccess() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);

        String prefix = "WX" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetMaintenanceMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0001");
        when(assetMaintenanceMapper.insert(any(AssetMaintenance.class))).thenReturn(1);

        MaintenanceCreateRequest req = new MaintenanceCreateRequest();
        req.setAssetId(10L);
        req.setReportUserId(5L);
        req.setFaultDesc("开机无显示");
        req.setRepairType(2);
        req.setRepairCompany("联想售后");

        mockMvc.perform(post("/api/maintenance")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0002"))
                .andExpect(jsonPath("$.data.repairCost").value(0))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.reportTime").isNotEmpty());

        verify(assetInfoMapper, never()).updateById(any(AssetInfo.class));
    }

    @Test
    void createMaintenanceFailsWhenAssetInUse() throws Exception {
        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(2);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);

        MaintenanceCreateRequest req = new MaintenanceCreateRequest();
        req.setAssetId(10L);
        req.setReportUserId(5L);
        req.setFaultDesc("无法开机");

        mockMvc.perform(post("/api/maintenance")
                        .requestAttr("userId", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("在用资产请先归还后再报修"));

        verify(assetMaintenanceMapper, never()).insert(any(AssetMaintenance.class));
    }

    @Test
    void acceptMaintenanceSuccess() throws Exception {
        AssetMaintenance maintenance = new AssetMaintenance();
        maintenance.setId(4L);
        maintenance.setBillNo("WX202612170001");
        maintenance.setAssetId(10L);
        maintenance.setStatus(0);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(1);

        when(assetMaintenanceMapper.selectById(4L)).thenReturn(maintenance);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetMaintenanceMapper.updateById(any(AssetMaintenance.class))).thenReturn(1);
        when(assetInfoMapper.update(isNull(), any())).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        MaintenanceActionRequest req = new MaintenanceActionRequest();
        req.setOperatorId(9L);

        mockMvc.perform(post("/api/maintenance/4/accept")
                        .requestAttr("userId", 9L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1));

        verify(assetInfoMapper).update(isNull(), any());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("MAINTENANCE", logCaptor.getValue().getBillType());
        assertEquals(1, logCaptor.getValue().getFromStatus());
        assertEquals(4, logCaptor.getValue().getToStatus());
    }

    @Test
    void finishMaintenancePassSuccess() throws Exception {
        AssetMaintenance maintenance = new AssetMaintenance();
        maintenance.setId(4L);
        maintenance.setBillNo("WX202612170001");
        maintenance.setAssetId(10L);
        maintenance.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(4);

        when(assetMaintenanceMapper.selectById(4L)).thenReturn(maintenance);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetMaintenanceMapper.updateById(any(AssetMaintenance.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        MaintenanceActionRequest req = new MaintenanceActionRequest();
        req.setOperatorId(8L);
        req.setAcceptResult(1);
        req.setRepairCost(new BigDecimal("350.00"));

        mockMvc.perform(post("/api/maintenance/4/finish")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.acceptUserId").value(8))
                .andExpect(jsonPath("$.data.repairCost").value(350.00))
                .andExpect(jsonPath("$.data.finishTime").isNotEmpty());

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(1, assetCaptor.getValue().getStatus());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals("MAINTENANCE", logCaptor.getValue().getBillType());
        assertEquals(4, logCaptor.getValue().getFromStatus());
        assertEquals(1, logCaptor.getValue().getToStatus());
        assertNotNull(logCaptor.getValue().getOperateTime());
    }

    @Test
    void finishMaintenanceFailKeepsRepairingAndNoFlowLog() throws Exception {
        AssetMaintenance maintenance = new AssetMaintenance();
        maintenance.setId(4L);
        maintenance.setBillNo("WX202612170001");
        maintenance.setAssetId(10L);
        maintenance.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(4);

        when(assetMaintenanceMapper.selectById(4L)).thenReturn(maintenance);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetMaintenanceMapper.updateById(any(AssetMaintenance.class))).thenReturn(1);

        MaintenanceActionRequest req = new MaintenanceActionRequest();
        req.setOperatorId(8L);
        req.setAcceptResult(2);
        req.setRepairCost(new BigDecimal("100.00"));

        mockMvc.perform(post("/api/maintenance/4/finish")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1));

        verify(assetInfoMapper, never()).updateById(any(AssetInfo.class));
        verify(assetFlowLogMapper, never()).insert(any(AssetFlowLog.class));
    }

    @Test
    void finishMaintenanceUnrepairableSetsIdleAndWritesFlowLog() throws Exception {
        AssetMaintenance maintenance = new AssetMaintenance();
        maintenance.setId(4L);
        maintenance.setBillNo("WX202612170001");
        maintenance.setAssetId(10L);
        maintenance.setStatus(1);

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(4);

        when(assetMaintenanceMapper.selectById(4L)).thenReturn(maintenance);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetMaintenanceMapper.updateById(any(AssetMaintenance.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        MaintenanceActionRequest req = new MaintenanceActionRequest();
        req.setOperatorId(8L);
        req.setAcceptResult(3);
        req.setRepairCost(new BigDecimal("50.00"));

        mockMvc.perform(post("/api/maintenance/4/finish")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(3));

        ArgumentCaptor<AssetInfo> assetCaptor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(assetCaptor.capture());
        assertEquals(1, assetCaptor.getValue().getStatus());

        ArgumentCaptor<AssetFlowLog> logCaptor = ArgumentCaptor.forClass(AssetFlowLog.class);
        verify(assetFlowLogMapper).insert(logCaptor.capture());
        assertEquals(4, logCaptor.getValue().getFromStatus());
        assertEquals(1, logCaptor.getValue().getToStatus());
        assertTrue(logCaptor.getValue().getRemark().contains("无法修复转处置"));
    }

    @Test
    void pageMaintenancesSuccess() throws Exception {
        AssetMaintenance maintenance = new AssetMaintenance();
        maintenance.setId(1L);
        maintenance.setBillNo("WX202612170001");
        maintenance.setAssetId(10L);
        maintenance.setStatus(1);

        Page<AssetMaintenance> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(maintenance));

        when(assetMaintenanceMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/maintenance")
                        .param("page", "1")
                        .param("size", "10")
                        .param("status", "1")
                        .param("assetId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].billNo").value("WX202612170001"));
    }
}
