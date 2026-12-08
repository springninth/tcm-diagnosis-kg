package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 登录响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginVO {

    private String token;
    private String tokenType;
    private Long expiresIn;

    private Long userId;
    private String username;
    private String realName;
    private String avatar;
    private List<String> roles;
    private List<SysMenuVO> menus;
}
