package com.manji.universityassets;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.manji.universityassets.controller.InventoryController;
import com.manji.universityassets.dto.InventoryCheckRequest;
import com.manji.universityassets.dto.InventoryCreateRequest;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetInventory;
import com.manji.universityassets.entity.AssetInventoryDetail;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.mapper.AssetInventoryDetailMapper;
import com.manji.universityassets.mapper.AssetInventoryMapper;
import com.manji.universityassets.service.impl.InventoryServiceImpl;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTests {

    @Mock
    private AssetInventoryMapper assetInventoryMapper;

    @Mock
    private AssetInventoryDetailMapper assetInventoryDetailMapper;

    @Mock
    private AssetInfoMapper assetInfoMapper;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AssetInventoryDetail.class);
        objectMapper = new ObjectMapper().findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        InventoryServiceImpl service = new InventoryServiceImpl(
                assetInventoryMapper, assetInventoryDetailMapper, assetInfoMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new InventoryController(service)).build();
    }

    @Test
    void createInventoryGeneratesDetailsAndCounts() throws Exception {
        AssetInfo a1 = new AssetInfo();
        a1.setId(1L);
        a1.setStatus(1);
        a1.setStorageLocation("A101");

        AssetInfo a2 = new AssetInfo();
        a2.setId(2L);
        a2.setStatus(2);
        a2.setStorageLocation("B202");

        String prefix = "PD" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        when(assetInfoMapper.selectList(any())).thenReturn(List.of(a1, a2));
        when(assetInventoryMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(prefix + "0001");
        when(assetInventoryMapper.insert(any(AssetInventory.class))).thenAnswer(inv -> {
            AssetInventory entity = inv.getArgument(0);
            entity.setId(100L);
            return 1;
        });
        when(assetInventoryDetailMapper.insert(any(AssetInventoryDetail.class))).thenReturn(1);

        InventoryCreateRequest req = new InventoryCreateRequest();
        req.setInventoryName("2026年底全校盘点");
        req.setStartDate(LocalDate.now());
        req.setEndDate(LocalDate.now().plusDays(10));

        mockMvc.perform(post("/api/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.billNo").value(prefix + "0002"))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.totalCount").value(2))
                .andExpect(jsonPath("$.data.checkedCount").value(0))
                .andExpect(jsonPath("$.data.diffCount").value(0));

        verify(assetInventoryDetailMapper, times(2)).insert(any(AssetInventoryDetail.class));
    }

    @Test
    void pageInventoriesAndDetailsSuccess() throws Exception {
        AssetInventory inv = new AssetInventory();
        inv.setId(10L);
        inv.setBillNo("PD202612170001");
        inv.setStatus(1);

        Page<AssetInventory> invPage = new Page<>(1, 10, 1);
        invPage.setRecords(List.of(inv));
        when(assetInventoryMapper.selectPage(any(Page.class), any())).thenReturn(invPage);

        mockMvc.perform(get("/api/inventory").param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1));

        AssetInventoryDetail detail = new AssetInventoryDetail();
        detail.setId(1L);
        detail.setInventoryId(10L);
        detail.setCheckResult(0);
        Page<AssetInventoryDetail> detailPage = new Page<>(1, 10, 1);
        detailPage.setRecords(List.of(detail));

        when(assetInventoryMapper.selectById(10L)).thenReturn(inv);
        when(assetInventoryDetailMapper.selectPage(any(Page.class), any())).thenReturn(detailPage);

        mockMvc.perform(get("/api/inventory/10/details").param("checkResult", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    void checkAssetUpdatesDetailAndRecalculatesCounts() throws Exception {
        AssetInventory inv = new AssetInventory();
        inv.setId(10L);
        inv.setStatus(1);
        inv.setTotalCount(5);

        AssetInfo asset = new AssetInfo();
        asset.setId(20L);
        asset.setAssetCode("ZC20260001");

        AssetInventoryDetail detail = new AssetInventoryDetail();
        detail.setId(30L);
        detail.setInventoryId(10L);
        detail.setAssetId(20L);
        detail.setCheckResult(0);

        when(assetInventoryMapper.selectById(10L)).thenReturn(inv);
        when(assetInfoMapper.selectOne(any())).thenReturn(asset);
        when(assetInventoryDetailMapper.selectOne(any())).thenReturn(detail);
        when(assetInventoryDetailMapper.updateById(any(AssetInventoryDetail.class))).thenReturn(1);
        when(assetInventoryDetailMapper.selectCount(any())).thenReturn(3L, 1L);
        when(assetInventoryMapper.updateById(any(AssetInventory.class))).thenReturn(1);

        InventoryCheckRequest req = new InventoryCheckRequest();
        req.setAssetCode("ZC20260001");
        req.setCheckResult(4);
        req.setActualLocation("实验楼B205");
        req.setCheckUserId(8L);

        mockMvc.perform(post("/api/inventory/10/check")
                        .requestAttr("userId", 8L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.checkResult").value(4))
                .andExpect(jsonPath("$.data.actualLocation").value("实验楼B205"))
                .andExpect(jsonPath("$.data.checkUserId").value(8))
                .andExpect(jsonPath("$.data.checkTime").isNotEmpty());

        ArgumentCaptor<AssetInventory> invCaptor = ArgumentCaptor.forClass(AssetInventory.class);
        verify(assetInventoryMapper).updateById(invCaptor.capture());
        assertEquals(3, invCaptor.getValue().getCheckedCount());
        assertEquals(1, invCaptor.getValue().getDiffCount());
    }

    @Test
    void finishInventoryMarksUncheckedAsLossAndFinishes() throws Exception {
        AssetInventory inv = new AssetInventory();
        inv.setId(10L);
        inv.setStatus(1);
        inv.setTotalCount(5);

        when(assetInventoryMapper.selectById(10L)).thenReturn(inv);
        when(assetInventoryDetailMapper.update(isNull(), any())).thenReturn(2);
        when(assetInventoryDetailMapper.selectCount(any())).thenReturn(5L, 3L);
        when(assetInventoryMapper.updateById(any(AssetInventory.class))).thenReturn(1);

        mockMvc.perform(post("/api/inventory/10/finish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.checkedCount").value(5))
                .andExpect(jsonPath("$.data.diffCount").value(3));

        verify(assetInventoryDetailMapper).update(isNull(), any());
        assertNotNull(inv.getCheckedCount());
    }
}
