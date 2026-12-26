package com.manji.universityassets.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

/**
 * 请求上下文认证信息读取工具
 */
public final class AuthUtils {

    private AuthUtils() {
    }

    public static Long getCurrentUserId(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        Object attr = request.getAttribute("userId");
        if (attr instanceof Number number) {
            return number.longValue();
        }
        if (attr instanceof String str && StringUtils.hasText(str)) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
