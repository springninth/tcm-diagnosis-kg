package org.blsys.zyzstp.service.sys;

import com.baomidou.mybatisplus.extension.service.IService;
import org.blsys.zyzstp.entity.sys.SysMenu;

import java.util.List;

public interface SysMenuService extends IService<SysMenu> {

    List<SysMenu> getMenusByUserId(Long userId);

    List<String> getPermissionsByUserId(Long userId);
}
