package org.blsys.zyzstp.service.sys.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.blsys.zyzstp.entity.sys.SysMenu;
import org.blsys.zyzstp.mapper.sys.SysMenuMapper;
import org.blsys.zyzstp.service.sys.SysMenuService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {

    @Override
    public List<SysMenu> getMenusByUserId(Long userId) {
        return baseMapper.selectMenusByUserId(userId);
    }

    @Override
    public List<String> getPermissionsByUserId(Long userId) {
        return baseMapper.selectPermissionsByUserId(userId);
    }
}
