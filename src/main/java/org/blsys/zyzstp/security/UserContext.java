package org.blsys.zyzstp.security;

import lombok.Data;

import java.util.List;

/**
 * 当前用户上下文信息
 */
@Data
public class UserContext {

    private Long userId;
    private String username;
    private List<String> roles;
}
