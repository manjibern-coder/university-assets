package com.manji.universityassets;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manji.universityassets.controller.AssetController;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.impl.AssetServiceImpl;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AssetControllerTests {

    @Mock
    private AssetInfoMapper assetInfoMapper;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        AssetServiceImpl assetService = new AssetServiceImpl(assetInfoMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new AssetController(assetService)).build();
    }

    @Test
    void pageAssetsSuccess() throws Exception {
        AssetInfo item = new AssetInfo();
        item.setId(1L);
        item.setAssetCode("ZC20260001");
        item.setAssetName("联想台式机");
        item.setStatus(1);

        Page<AssetInfo> pageResult = new Page<>(1, 5, 1);
        pageResult.setRecords(List.of(item));

        when(assetInfoMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/assets")
                        .param("page", "1")
                        .param("size", "5")
                        .param("assetName", "联想")
                        .param("categoryId", "2")
                        .param("status", "1")
                        .param("deptId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].assetName").value("联想台式机"));
    }

    @Test
    void getAssetDetailSuccessAndNotFound() throws Exception {
        AssetInfo item = new AssetInfo();
        item.setId(10L);
        item.setAssetCode("ZC20260010");
        item.setAssetName("示波器");

        when(assetInfoMapper.selectById(10L)).thenReturn(item);
        when(assetInfoMapper.selectById(99L)).thenReturn(null);

        mockMvc.perform(get("/api/assets/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.assetCode").value("ZC20260010"));

        mockMvc.perform(get("/api/assets/99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    void createAssetGeneratesCodeAndForcesPendingStatus() throws Exception {
        String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "ZC" + today;
        when(assetInfoMapper.selectMaxAssetCodeByPrefix(anyString())).thenReturn(prefix + "0007");
        when(assetInfoMapper.insert(any(AssetInfo.class))).thenReturn(1);

        AssetInfo payload = new AssetInfo();
        payload.setAssetCode("SHOULD_BE_IGNORED");
        payload.setAssetName("高拍仪");
        payload.setCategoryId(2L);
        payload.setDeptId(3L);
        payload.setOriginalValue(new BigDecimal("1999.00"));
        payload.setStatus(9);

        mockMvc.perform(post("/api/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.assetCode").value(prefix + "0008"))
                .andExpect(jsonPath("$.data.status").value(0));
    }

    @Test
    void updateAssetDoesNotChangeStatusOrAssetCode() throws Exception {
        AssetInfo existing = new AssetInfo();
        existing.setId(5L);
        existing.setAssetCode("ZC20260005");
        existing.setAssetName("旧名称");
        existing.setCategoryId(1L);
        existing.setDeptId(2L);
        existing.setStatus(2);

        when(assetInfoMapper.selectById(5L)).thenReturn(existing);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);

        AssetInfo updateReq = new AssetInfo();
        updateReq.setAssetCode("HACKED_CODE");
        updateReq.setAssetName("新名称");
        updateReq.setStatus(0);
        updateReq.setRemark("已更新备注");

        mockMvc.perform(put("/api/assets/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.assetCode").value("ZC20260005"))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.assetName").value("新名称"))
                .andExpect(jsonPath("$.data.remark").value("已更新备注"));

        ArgumentCaptor<AssetInfo> captor = ArgumentCaptor.forClass(AssetInfo.class);
        verify(assetInfoMapper).updateById(captor.capture());
        assertEquals("ZC20260005", captor.getValue().getAssetCode());
        assertEquals(2, captor.getValue().getStatus());
    }
}
