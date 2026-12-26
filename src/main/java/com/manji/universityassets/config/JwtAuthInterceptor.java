package com.manji.universityassets.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manji.universityassets.common.JwtUtil;
import com.manji.universityassets.common.R;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * JWT 认证与基于角色的访问控制（RBAC）拦截器
 */
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> ADMIN_AND_ASSET_ADMIN = Set.of("ADMIN", "ASSET_ADMIN");
    private static final Set<String> DISPOSAL_APPROVERS = Set.of("ADMIN", "ASSET_ADMIN", "APPROVER");
    private static final Pattern DISPOSAL_APPROVE_OR_REJECT_PATTERN =
            Pattern.compile("^/api/disposal/\\d+/(approve|reject)$");

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        String token = extractBearerToken(authHeader);
        if (!StringUtils.hasText(token)) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "未登录或登录已过期");
            return false;
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(token);
        } catch (JwtException | IllegalArgumentException ex) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "未登录或登录已过期");
            return false;
        }

        Long userId = extractUserId(claims.get("userId"));
        Object rawRoles = claims.get("roles");
        Set<String> roleSet = extractRoles(rawRoles);

        request.setAttribute("userId", userId);
        request.setAttribute("username", claims.get("username", String.class));
        request.setAttribute("roles", rawRoles);

        if (!isAuthorized(request.getMethod(), normalizePath(request.getRequestURI()), roleSet)) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "无权限执行该操作");
            return false;
        }

        return true;
    }

    private boolean isAuthorized(String method, String path, Set<String> roles) {
        if (HttpMethod.GET.matches(method)) {
            return true;
        }

        if (HttpMethod.POST.matches(method)
                && ("/api/borrow".equals(path) || "/api/maintenance".equals(path))) {
            return true;
        }

        if (HttpMethod.POST.matches(method)
                && DISPOSAL_APPROVE_OR_REJECT_PATTERN.matcher(path).matches()) {
            return hasAnyRole(roles, DISPOSAL_APPROVERS);
        }

        return hasAnyRole(roles, ADMIN_AND_ASSET_ADMIN);
    }

    private boolean hasAnyRole(Set<String> userRoles, Set<String> allowedRoles) {
        if (userRoles.isEmpty()) {
            return false;
        }
        for (String role : userRoles) {
            if (allowedRoles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    private String normalizePath(String uri) {
        if (!StringUtils.hasText(uri)) {
            return "";
        }
        if (uri.length() > 1 && uri.endsWith("/")) {
            return uri.substring(0, uri.length() - 1);
        }
        return uri;
    }

    private Long extractUserId(Object userIdObj) {
        if (userIdObj instanceof Number number) {
            return number.longValue();
        }
        if (userIdObj instanceof String str && StringUtils.hasText(str)) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Set<String> extractRoles(Object rolesObj) {
        if (rolesObj instanceof Collection<?> collection) {
            Set<String> result = new HashSet<>();
            for (Object item : collection) {
                if (item != null) {
                    String role = String.valueOf(item).trim();
                    if (!role.isEmpty()) {
                        result.add(role);
                    }
                }
            }
            return result;
        }
        return Collections.emptySet();
    }

    private String extractBearerToken(String authHeader) {
        if (!StringUtils.hasText(authHeader)) {
            return null;
        }
        String trimmed = authHeader.trim();
        if (!trimmed.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return null;
        }
        while (trimmed.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            trimmed = trimmed.substring(BEARER_PREFIX.length()).trim();
        }
        return trimmed;
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(status, message)));
    }
}
