package org.blsys.zyzstp.service.sys.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.blsys.zyzstp.entity.sys.SysRole;
import org.blsys.zyzstp.mapper.sys.SysRoleMapper;
import org.blsys.zyzstp.service.sys.SysRoleService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    @Override
    public List<SysRole> getRolesByUserId(Long userId) {
        return baseMapper.selectRolesByUserId(userId);
    }
}
