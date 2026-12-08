package org.blsys.zyzstp.service.sys;

import com.baomidou.mybatisplus.extension.service.IService;
import org.blsys.zyzstp.entity.sys.SysRole;

import java.util.List;

public interface SysRoleService extends IService<SysRole> {

    List<SysRole> getRolesByUserId(Long userId);
}
