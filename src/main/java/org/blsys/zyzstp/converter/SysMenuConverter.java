package org.blsys.zyzstp.converter;

import org.blsys.zyzstp.entity.sys.SysMenu;
import org.blsys.zyzstp.vo.SysMenuVO;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 菜单实体转换器
 */
public class SysMenuConverter {

    public static SysMenuVO toVO(SysMenu entity) {
        if (entity == null) {
            return null;
        }
        return SysMenuVO.builder()
                .id(entity.getId())
                .parentId(entity.getParentId())
                .menuName(entity.getMenuName())
                .menuType(entity.getMenuType())
                .icon(entity.getIcon())
                .path(entity.getPath())
                .component(entity.getComponent())
                .permission(entity.getPermission())
                .sortOrder(entity.getSortOrder())
                .isVisible(entity.getIsVisible())
                .isCache(entity.getIsCache())
                .build();
    }

    public static List<SysMenuVO> toVOList(List<SysMenu> entities) {
        if (entities == null) {
            return null;
        }
        return entities.stream()
                .map(SysMenuConverter::toVO)
                .collect(Collectors.toList());
    }

    /**
     * 构建树形菜单结构
     */
    public static List<SysMenuVO> buildTree(List<SysMenuVO> menus) {
        if (menus == null || menus.isEmpty()) {
            return new ArrayList<>();
        }

        Map<Long, List<SysMenuVO>> childrenMap = menus.stream()
                .filter(m -> m.getParentId() != null && m.getParentId() > 0)
                .collect(Collectors.groupingBy(SysMenuVO::getParentId));

        List<SysMenuVO> roots = menus.stream()
                .filter(m -> m.getParentId() == null || m.getParentId() == 0)
                .collect(Collectors.toList());

        for (SysMenuVO root : roots) {
            setChildren(root, childrenMap);
        }

        return roots;
    }

    private static void setChildren(SysMenuVO parent, Map<Long, List<SysMenuVO>> childrenMap) {
        List<SysMenuVO> children = childrenMap.get(parent.getId());
        if (children != null) {
            parent.setChildren(children);
            for (SysMenuVO child : children) {
                setChildren(child, childrenMap);
            }
        }
    }
}
