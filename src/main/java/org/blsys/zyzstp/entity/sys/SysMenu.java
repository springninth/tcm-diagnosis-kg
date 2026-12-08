package org.blsys.zyzstp.entity.sys;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统菜单实体 - RBAC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_menu")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("parent_id")
    private Long parentId;

    @TableField("menu_name")
    private String menuName;

    @TableField("menu_type")
    private Integer menuType;

    private String icon;

    private String path;

    private String component;

    private String permission;

    @TableField("sort_order")
    private Integer sortOrder;

    private Integer status;

    @TableField("is_external")
    private Integer isExternal;

    @TableField("is_cache")
    private Integer isCache;

    @TableField("is_visible")
    private Integer isVisible;

    @TableLogic
    private Integer deleted;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private List<SysMenu> children;
}
