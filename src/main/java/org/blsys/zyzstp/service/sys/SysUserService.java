package org.blsys.zyzstp.service.sys;

import com.baomidou.mybatisplus.extension.service.IService;
import org.blsys.zyzstp.entity.sys.SysUser;

public interface SysUserService extends IService<SysUser> {

    SysUser getByUsername(String username);
}
