package com.manji.universityassets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manji.universityassets.common.JwtUtil;
import com.manji.universityassets.common.R;
import com.manji.universityassets.config.JwtAuthInterceptor;
import com.manji.universityassets.controller.InboundController;
import com.manji.universityassets.dto.InboundCreateRequest;
import com.manji.universityassets.entity.AssetDisposal;
import com.manji.universityassets.entity.AssetFlowLog;
import com.manji.universityassets.entity.AssetInbound;
import com.manji.universityassets.entity.AssetInfo;
import com.manji.universityassets.mapper.AssetDisposalMapper;
import com.manji.universityassets.mapper.AssetFlowLogMapper;
import com.manji.universityassets.mapper.AssetInboundMapper;
import com.manji.universityassets.mapper.AssetInfoMapper;
import com.manji.universityassets.service.impl.DisposalServiceImpl;
import com.manji.universityassets.service.impl.InboundServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SecurityRbacTests {

    private JwtUtil jwtUtil;
    private JwtAuthInterceptor interceptor;
    private ObjectMapper objectMapper;

    @Mock
    private AssetDisposalMapper assetDisposalMapper;

    @Mock
    private AssetInfoMapper assetInfoMapper;

    @Mock
    private AssetFlowLogMapper assetFlowLogMapper;

    @Mock
    private AssetInboundMapper assetInboundMapper;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("university-assets-dev-jwt-secret-key-2026-32-chars", 24);
        objectMapper = new ObjectMapper();
        interceptor = new JwtAuthInterceptor(jwtUtil, objectMapper);
    }

    @Test
    void userRoleAllowedOnlyQueriesAndBorrowOrMaintenanceCreate() throws Exception {
        String userToken = jwtUtil.generateToken(10L, "student1", List.of("USER"));

        assertTrue(invokeInterceptor("GET", "/api/assets", userToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/borrow", userToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/maintenance", userToken).allowed());

        String[] forbiddenEndpoints = {
                "POST /api/assets",
                "PUT /api/assets/1",
                "POST /api/inbound",
                "POST /api/inbound/1/accept",
                "POST /api/borrow/1/confirm",
                "POST /api/return",
                "POST /api/return/1/confirm",
                "POST /api/transfer",
                "POST /api/transfer/1/send",
                "POST /api/transfer/1/receive",
                "POST /api/transfer/1/reject",
                "POST /api/maintenance/1/accept",
                "POST /api/maintenance/1/finish",
                "POST /api/inventory",
                "POST /api/inventory/1/check",
                "POST /api/inventory/1/finish",
                "POST /api/disposal",
                "POST /api/disposal/1/approve",
                "POST /api/disposal/1/reject"
        };

        for (String endpoint : forbiddenEndpoints) {
            String[] parts = endpoint.split(" ");
            InterceptorResult result = invokeInterceptor(parts[0], parts[1], userToken);
            assertFalse(result.allowed(), "Expected 403 for USER on " + endpoint);
            assertEquals(403, result.response().getStatus());
            R<?> body = objectMapper.readValue(result.response().getContentAsString(), R.class);
            assertEquals(403, body.getCode());
        }
    }

    @Test
    void approverRoleCanApproveDisposalButCannotManageAssets() throws Exception {
        String approverToken = jwtUtil.generateToken(20L, "approver1", List.of("APPROVER"));

        assertTrue(invokeInterceptor("GET", "/api/disposal", approverToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/disposal/1/approve", approverToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/disposal/1/reject", approverToken).allowed());

        InterceptorResult forbidden = invokeInterceptor("POST", "/api/assets", approverToken);
        assertFalse(forbidden.allowed());
        assertEquals(403, forbidden.response().getStatus());
    }

    @Test
    void assetAdminAndAdminAllowedAllEndpoints() throws Exception {
        String adminToken = jwtUtil.generateToken(1L, "admin", List.of("ADMIN"));
        String assetAdminToken = jwtUtil.generateToken(2L, "asset_admin", List.of("ASSET_ADMIN"));

        assertTrue(invokeInterceptor("POST", "/api/assets", adminToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/inbound/1/accept", assetAdminToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/disposal/1/approve", assetAdminToken).allowed());
        assertTrue(invokeInterceptor("POST", "/api/inventory/1/finish", assetAdminToken).allowed());
    }

    @Test
    void controllerIgnoresSpoofedOperatorIdAndUsesTokenUserId() throws Exception {
        InboundServiceImpl inboundService = new InboundServiceImpl(assetInboundMapper, assetInfoMapper, assetFlowLogMapper);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new InboundController(inboundService)).build();

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(0);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);
        when(assetInboundMapper.selectMaxBillNoByPrefix(anyString())).thenReturn(null);
        when(assetInboundMapper.insert(any(AssetInbound.class))).thenReturn(1);

        InboundCreateRequest req = new InboundCreateRequest();
        req.setAssetId(10L);
        req.setOperatorId(999L);

        mockMvc.perform(post("/api/inbound")
                        .requestAttr("userId", 42L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // Also verify accept uses 42L instead of spoofed 999L
        AssetInbound inbound = new AssetInbound();
        inbound.setId(5L);
        inbound.setBillNo("RK202612260001");
        inbound.setAssetId(10L);
        inbound.setStatus(0);
        when(assetInboundMapper.selectById(5L)).thenReturn(inbound);
        when(assetInboundMapper.updateById(any(AssetInbound.class))).thenReturn(1);
        when(assetInfoMapper.updateById(any(AssetInfo.class))).thenReturn(1);
        when(assetFlowLogMapper.insert(any(AssetFlowLog.class))).thenReturn(1);

        mockMvc.perform(post("/api/inbound/5/accept")
                        .requestAttr("userId", 42L)
                        .param("operatorId", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.acceptUserId").value(42));
    }

    @Test
    void disposalRejectsSelfApprovalAndDuplicateSameLevelApproval() {
        DisposalServiceImpl disposalService = new DisposalServiceImpl(
                assetDisposalMapper, assetInfoMapper, assetFlowLogMapper);

        AssetDisposal disposal = new AssetDisposal();
        disposal.setId(1L);
        disposal.setAssetId(10L);
        disposal.setApplyUserId(5L);
        disposal.setStatus(0);

        when(assetDisposalMapper.selectById(1L)).thenReturn(disposal);

        R<AssetDisposal> selfApproveRes = disposalService.approveDisposal(1L, 5L, BigDecimal.ZERO);
        assertEquals(500, selfApproveRes.getCode());
        assertEquals("审批人不能与申请人相同", selfApproveRes.getMsg());

        AssetInfo asset = new AssetInfo();
        asset.setId(10L);
        asset.setStatus(5);
        disposal.setDeptApproveUserId(7L);
        when(assetInfoMapper.selectById(10L)).thenReturn(asset);

        R<AssetDisposal> dupLevelRes = disposalService.approveDisposal(1L, 8L, BigDecimal.ZERO);
        assertEquals(500, dupLevelRes.getCode());
        assertEquals("一级审批已完成，不能重复审批", dupLevelRes.getMsg());
    }

    private InterceptorResult invokeInterceptor(String method, String uri, String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean allowed = interceptor.preHandle(request, response, new Object());
        return new InterceptorResult(allowed, response);
    }

    private record InterceptorResult(boolean allowed, MockHttpServletResponse response) {
    }
}
