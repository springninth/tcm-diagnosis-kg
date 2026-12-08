package org.blsys.zyzstp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.converter.SysMenuConverter;
import org.blsys.zyzstp.dto.LoginDTO;
import org.blsys.zyzstp.entity.sys.SysMenu;
import org.blsys.zyzstp.entity.sys.SysRole;
import org.blsys.zyzstp.entity.sys.SysUser;
import org.blsys.zyzstp.security.JwtTokenUtil;
import org.blsys.zyzstp.service.sys.SysMenuService;
import org.blsys.zyzstp.service.sys.SysRoleService;
import org.blsys.zyzstp.service.sys.SysUserService;
import org.blsys.zyzstp.vo.LoginVO;
import org.blsys.zyzstp.vo.SysMenuVO;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证服务
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final SysMenuService sysMenuService;
    private final JwtTokenUtil jwtTokenUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(
            BCryptPasswordEncoder.BCryptVersion.$2A, 10);

    /**
     * 用户登录
     */
    public LoginVO login(LoginDTO loginDTO) {
        // 1. 查询用户
        SysUser user = sysUserService.getByUsername(loginDTO.getUsername());
        if (user == null) {
            log.warn("Login failed: user not found - {}", loginDTO.getUsername());
            throw new RuntimeException("用户名或密码错误");
        }

        // 2. 校验密码
        if (!passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
            log.warn("Login failed: invalid password - {}", loginDTO.getUsername());
            throw new RuntimeException("用户名或密码错误");
        }

        // 3. 检查用户状态
        if (user.getStatus() == null || user.getStatus() != 1) {
            log.warn("Login failed: user disabled - {}", loginDTO.getUsername());
            throw new RuntimeException("用户已被禁用");
        }

        // 4. 获取用户角色
        List<SysRole> roles = sysRoleService.getRolesByUserId(user.getId());
        List<String> roleCodes = roles.stream()
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());

        // 5. 生成 JWT Token
        String token = jwtTokenUtil.generateToken(user.getId(), user.getUsername(), roleCodes);

        // 6. 获取用户菜单（树形结构）
        List<SysMenu> menus = sysMenuService.getMenusByUserId(user.getId());
        List<SysMenuVO> menuVOs = SysMenuConverter.toVOList(menus);
        List<SysMenuVO> treeMenus = SysMenuConverter.buildTree(menuVOs);

        // 7. 更新登录信息
        user.setLastLoginTime(LocalDateTime.now());
        sysUserService.updateById(user);

        log.info("User logged in: {} ({}), roles: {}", user.getUsername(), user.getId(), roleCodes);

        // 8. 构建响应
        return buildLoginVO(user, roleCodes, treeMenus, token);
    }

    public LoginVO getCurrentUserInfo(Long userId) {
        if (userId == null) {
            throw new RuntimeException("未登录或认证已过期");
        }

        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        List<SysRole> roles = sysRoleService.getRolesByUserId(user.getId());
        List<String> roleCodes = roles.stream()
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());

        List<SysMenu> menus = sysMenuService.getMenusByUserId(user.getId());
        List<SysMenuVO> menuVOs = SysMenuConverter.toVOList(menus);
        List<SysMenuVO> treeMenus = SysMenuConverter.buildTree(menuVOs);

        return buildLoginVO(user, roleCodes, treeMenus, null);
    }

    private LoginVO buildLoginVO(SysUser user, List<String> roleCodes, List<SysMenuVO> treeMenus, String token) {
        return LoginVO.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(86400L) // 24小时
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .avatar(user.getAvatar())
                .roles(roleCodes)
                .menus(treeMenus)
                .build();
    }
}
