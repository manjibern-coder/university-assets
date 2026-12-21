package com.manji.universityassets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manji.universityassets.common.JwtUtil;
import com.manji.universityassets.controller.AuthController;
import com.manji.universityassets.dto.LoginRequest;
import com.manji.universityassets.entity.SysRole;
import com.manji.universityassets.entity.SysUser;
import com.manji.universityassets.entity.SysUserRole;
import com.manji.universityassets.mapper.SysRoleMapper;
import com.manji.universityassets.mapper.SysUserMapper;
import com.manji.universityassets.mapper.SysUserRoleMapper;
import com.manji.universityassets.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthLoginTests {

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private SysUserRoleMapper sysUserRoleMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    private MockMvc mockMvc;
    private JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("university-assets-test-jwt-secret-key-2026-32chars", 24);
        AuthServiceImpl authService = new AuthServiceImpl(sysUserMapper, sysUserRoleMapper, sysRoleMapper, jwtUtil);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService)).build();
    }

    @Test
    void loginSuccess() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword(encoder.encode("123456"));
        user.setRealName("管理员");
        user.setStatus(1);
        user.setDeleted(0);

        SysUserRole ur1 = new SysUserRole();
        ur1.setUserId(1L);
        ur1.setRoleId(10L);

        SysUserRole ur2 = new SysUserRole();
        ur2.setUserId(1L);
        ur2.setRoleId(20L);

        SysRole r1 = new SysRole();
        r1.setId(10L);
        r1.setRoleCode("ADMIN");
        r1.setRoleName("系统管理员");

        SysRole r2 = new SysRole();
        r2.setId(20L);
        r2.setRoleCode("AUDITOR");
        r2.setRoleName("资产审核员");

        when(sysUserMapper.selectOne(any())).thenReturn(user);
        when(sysUserRoleMapper.selectList(any())).thenReturn(List.of(ur1, ur2));
        when(sysRoleMapper.selectList(any())).thenReturn(List.of(r1, r2));

        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("123456");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.realName").value("管理员"))
                .andExpect(jsonPath("$.data.roles[0]").value("ADMIN"))
                .andExpect(jsonPath("$.data.roles[1]").value("AUDITOR"));
    }

    @Test
    void loginSuccessWithNoRoles() throws Exception {
        SysUser user = new SysUser();
        user.setId(3L);
        user.setUsername("normal");
        user.setPassword(encoder.encode("123456"));
        user.setRealName("普通用户");
        user.setStatus(1);

        when(sysUserMapper.selectOne(any())).thenReturn(user);
        when(sysUserRoleMapper.selectList(any())).thenReturn(Collections.emptyList());

        LoginRequest req = new LoginRequest();
        req.setUsername("normal");
        req.setPassword("123456");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.roles").isArray())
                .andExpect(jsonPath("$.data.roles").isEmpty());

        verify(sysRoleMapper, never()).selectList(any());
    }

    @Test
    void loginFailsWhenUserNotFound() throws Exception {
        when(sysUserMapper.selectOne(any())).thenReturn(null);

        LoginRequest req = new LoginRequest();
        req.setUsername("unknown");
        req.setPassword("123456");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    void loginFailsWhenUserDisabled() throws Exception {
        SysUser user = new SysUser();
        user.setId(2L);
        user.setUsername("disabled");
        user.setPassword(encoder.encode("123456"));
        user.setStatus(0);

        when(sysUserMapper.selectOne(any())).thenReturn(user);

        LoginRequest req = new LoginRequest();
        req.setUsername("disabled");
        req.setPassword("123456");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    void loginFailsWhenPasswordWrong() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword(encoder.encode("123456"));
        user.setStatus(1);

        when(sysUserMapper.selectOne(any())).thenReturn(user);

        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("wrong");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }
}
