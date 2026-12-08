package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private String username;
    private String password;
    private String role; // ADMIN, DOCTOR
    private String realName;
    private String phone;
    private Boolean enabled;
    private Long createTime;

    public User(String username, String password, String role, String realName) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.realName = realName;
        this.enabled = true;
        this.createTime = System.currentTimeMillis();
    }
}
