package com.manji.universityassets.service;

import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.LoginRequest;
import com.manji.universityassets.dto.LoginResponse;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 用户登录
     *
     * @param request 登录请求
     * @return 登录结果
     */
    R<LoginResponse> login(LoginRequest request);
}
