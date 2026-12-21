package com.manji.universityassets;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.manji.universityassets.common.JwtUtil;
import com.manji.universityassets.common.R;
import com.manji.universityassets.entity.AssetBorrow;
import com.manji.universityassets.entity.AssetDisposal;
import com.manji.universityassets.entity.AssetInbound;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.entity.AssetInventory;
import com.manji.universityassets.entity.AssetMaintenance;
import com.manji.universityassets.entity.AssetReturn;
import com.manji.universityassets.entity.AssetTransfer;
import com.manji.universityassets.service.AssetService;
import com.manji.universityassets.service.BorrowService;
import com.manji.universityassets.service.DisposalService;
import com.manji.universityassets.service.InboundService;
import com.manji.universityassets.service.InventoryService;
import com.manji.universityassets.service.MaintenanceService;
import com.manji.universityassets.service.ReturnService;
import com.manji.universityassets.service.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UniversityAssetsApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AssetService assetService;

    @Autowired
    private InboundService inboundService;

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private ReturnService returnService;

    @Autowired
    private TransferService transferService;

    @Autowired
    private MaintenanceService maintenanceService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private DisposalService disposalService;

    @Test
    void contextLoads() {
    }

    @Test
    void assetPaginationWorks() {
        R<IPage<AssetInfo>> res = assetService.pageAssets(1, 5, null, null, null, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void inboundPaginationWorks() {
        R<IPage<AssetInbound>> res = inboundService.pageInbounds(1, 5, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void borrowPaginationWorks() {
        R<IPage<AssetBorrow>> res = borrowService.pageBorrows(1, 5, null, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void returnPaginationWorks() {
        R<IPage<AssetReturn>> res = returnService.pageReturns(1, 5, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void transferPaginationWorks() {
        R<IPage<AssetTransfer>> res = transferService.pageTransfers(1, 5, null, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void maintenancePaginationWorks() {
        R<IPage<AssetMaintenance>> res = maintenanceService.pageMaintenances(1, 5, null, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void inventoryPaginationWorks() {
        R<IPage<AssetInventory>> res = inventoryService.pageInventories(1, 5, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void disposalPaginationWorks() {
        R<IPage<AssetDisposal>> res = disposalService.pageDisposals(1, 5, null, null);
        assertEquals(200, res.getCode());
        assertNotNull(res.getData());
        assertTrue(res.getData().getTotal() >= res.getData().getRecords().size());
        assertTrue(res.getData().getRecords().size() <= 5);
    }

    @Test
    void openApiAndKnife4jDocEndpointsWork() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("高校固定资产信息管理系统接口文档"))
                .andExpect(jsonPath("$.info.version").value("1.0"))
                .andExpect(jsonPath("$.components.securitySchemes.Authorization.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.Authorization.scheme").value("bearer"));

        mockMvc.perform(get("/doc.html"))
                .andExpect(status().isOk());
    }

    @Test
    void jwtInterceptorProtectsApiAndAllowsWhitelist() throws Exception {
        mockMvc.perform(get("/api/assets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("未登录或登录已过期"));

        mockMvc.perform(get("/api/assets")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("未登录或登录已过期"));

        String token = jwtUtil.generateToken(1L, "admin", java.util.List.of("ADMIN"));
        mockMvc.perform(get("/api/assets")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(request().attribute("username", "admin"));

        mockMvc.perform(get("/api/assets/1")
                        .header("Authorization", "Bearer Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(request().attribute("username", "admin"));

        mockMvc.perform(options("/api/assets"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"nonexistent\",\"password\":\"wrong\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

}
