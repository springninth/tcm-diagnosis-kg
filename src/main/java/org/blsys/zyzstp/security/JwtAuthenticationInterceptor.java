package org.blsys.zyzstp.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * JWT 认证拦截器
 * 解析 Token，校验权限，将用户信息存入 ThreadLocal
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationInterceptor implements HandlerInterceptor {

    private final JwtTokenUtil jwtTokenUtil;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    // 白名单路径（不需要认证）
    private static final List<String> WHITE_LIST = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/public/",
            "/error"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();

        // 检查白名单
        for (String whitePath : WHITE_LIST) {
            if (requestUri.startsWith(whitePath)) {
                return true;
            }
        }

        // 获取 Token
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(BEARER_PREFIX)) {
            log.warn("Missing or invalid Authorization header: {}", requestUri);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未提供有效的认证令牌\"}");
            return false;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        // 验证 Token
        if (!jwtTokenUtil.validateToken(token) || jwtTokenUtil.isTokenExpired(token)) {
            log.warn("Invalid or expired token: {}", requestUri);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"认证令牌无效或已过期\"}");
            return false;
        }

        // 解析用户信息并存入 ThreadLocal
        Long userId = jwtTokenUtil.getUserIdFromToken(token);
        String username = jwtTokenUtil.getUsernameFromToken(token);
        List<String> roles = jwtTokenUtil.getRolesFromToken(token);

        UserContext context = new UserContext();
        context.setUserId(userId);
        context.setUsername(username);
        context.setRoles(roles);
        UserContextHolder.setContext(context);

        log.debug("Authenticated user: {} ({}), roles: {}", username, userId, roles);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 请求完成后清除 ThreadLocal，防止内存泄漏
        UserContextHolder.clear();
    }
}
