package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 系统菜单 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysMenuVO {

    private Long id;
    private Long parentId;
    private String menuName;
    private Integer menuType;
    private String icon;
    private String path;
    private String component;
    private String permission;
    private Integer sortOrder;
    private Integer isVisible;
    private Integer isCache;
    private List<SysMenuVO> children;
}
