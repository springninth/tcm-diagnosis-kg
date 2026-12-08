package org.blsys.zyzstp.controller;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.model.User;
import org.blsys.zyzstp.service.DataStorageService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理控制器 - 仅限管理员
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class UserController {

    private final DataStorageService dataStorageService;

    /**
     * 获取所有用户列表
     */
    @GetMapping
    public ApiResponse<List<UserVO>> getAllUsers() {
        try {
            List<UserVO> users = dataStorageService.getAllUsers().stream()
                    .map(this::toVO)
                    .collect(Collectors.toList());
            return ApiResponse.success(users);
        } catch (Exception e) {
            return ApiResponse.error("获取用户列表失败: " + e.getMessage());
        }
    }

    /**
     * 创建新用户（医生账号）
     */
    @PostMapping
    public ApiResponse<UserVO> createUser(@RequestBody User user) {
        try {
            if (user.getUsername() == null || user.getPassword() == null) {
                return ApiResponse.error("用户名和密码不能为空");
            }
            if (user.getRole() == null) {
                user.setRole("DOCTOR"); // 默认创建医生账号
            }
            User created = dataStorageService.createUser(user);
            return ApiResponse.success(toVO(created));
        } catch (Exception e) {
            return ApiResponse.error("创建用户失败: " + e.getMessage());
        }
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/{username}")
    public ApiResponse<UserVO> updateUser(@PathVariable String username, @RequestBody User user) {
        try {
            User updated = dataStorageService.updateUser(username, user);
            return ApiResponse.success(toVO(updated));
        } catch (Exception e) {
            return ApiResponse.error("更新用户失败: " + e.getMessage());
        }
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{username}")
    public ApiResponse<String> deleteUser(@PathVariable String username) {
        try {
            dataStorageService.deleteUser(username);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            return ApiResponse.error("删除用户失败: " + e.getMessage());
        }
    }

    /**
     * 重置密码
     */
    @PostMapping("/{username}/reset-password")
    public ApiResponse<String> resetPassword(@PathVariable String username, @RequestBody PasswordResetRequest request) {
        try {
            User user = new User();
            user.setPassword(request.getNewPassword());
            dataStorageService.updateUser(username, user);
            return ApiResponse.success("密码重置成功");
        } catch (Exception e) {
            return ApiResponse.error("重置密码失败: " + e.getMessage());
        }
    }

    /**
     * 获取医师列表（用于下拉选择）
     */
    @GetMapping("/doctors")
    public ApiResponse<List<UserVO>> getDoctors() {
        try {
            List<UserVO> doctors = dataStorageService.getAllUsers().stream()
                    .filter(u -> "DOCTOR".equals(u.getRole()))
                    .map(this::toVO)
                    .collect(Collectors.toList());
            return ApiResponse.success(doctors);
        } catch (Exception e) {
            return ApiResponse.error("获取医师列表失败: " + e.getMessage());
        }
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setPhone(user.getPhone());
        vo.setEnabled(user.getEnabled());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    /**
     * 用户VO（不包含密码）
     */
    public static class UserVO {
        private String username;
        private String realName;
        private String role;
        private String phone;
        private Boolean enabled;
        private Long createTime;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRealName() {
            return realName;
        }

        public void setRealName(String realName) {
            this.realName = realName;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public Boolean getEnabled() {
            return enabled;
        }

        public void setEnabled(Boolean enabled) {
            this.enabled = enabled;
        }

        public Long getCreateTime() {
            return createTime;
        }

        public void setCreateTime(Long createTime) {
            this.createTime = createTime;
        }
    }

    /**
     * 密码重置请求
     */
    public static class PasswordResetRequest {
        private String newPassword;

        public String getNewPassword() {
            return newPassword;
        }

        public void setNewPassword(String newPassword) {
            this.newPassword = newPassword;
        }
    }
}
