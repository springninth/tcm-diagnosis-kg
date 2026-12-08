package org.blsys.zyzstp.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.dto.LoginDTO;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.security.UserContextHolder;
import org.blsys.zyzstp.service.AuthService;
import org.blsys.zyzstp.vo.LoginVO;
import org.springframework.web.bind.annotation.*;

/**
 * 统一认证控制器 - JWT 登录鉴权
 * 废除原内存存储的登录逻辑，接入标准 RBAC
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    /**
     * 用户登录
     * 验证账密并下发包含角色信息的 JWT Token
     */
    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        try {
            LoginVO loginVO = authService.login(loginDTO);
            return ApiResponse.success(loginVO);
        } catch (RuntimeException e) {
            return ApiResponse.error(e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error("登录失败: " + e.getMessage());
        }
    }

    /**
     * 用户登出（前端清除 Token 即可，后端记录日志）
     */
    @PostMapping("/logout")
    public ApiResponse<String> logout() {
        Long userId = UserContextHolder.getUserId();
        String username = UserContextHolder.getUsername();
        // 后端 JWT 无状态，登出只需前端清除 Token
        // 可选：将 Token 加入黑名单（Redis）
        return ApiResponse.success("登出成功" + (username != null ? " [" + username + "]" : ""));
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/current")
    public ApiResponse<LoginVO> getCurrentUser() {
        Long userId = UserContextHolder.getUserId();

        if (userId == null) {
            return ApiResponse.error(401, "未登录或认证已过期");
        }

        try {
            return ApiResponse.success(authService.getCurrentUserInfo(userId));
        } catch (RuntimeException e) {
            return ApiResponse.error(401, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error("获取当前用户信息失败: " + e.getMessage());
        }
    }

    /**
     * 刷新 Token（可选实现）
     */
    @PostMapping("/refresh")
    public ApiResponse<LoginVO> refreshToken() {
        // 实现 Token 刷新逻辑
        return ApiResponse.error("功能暂未实现");
    }
}
