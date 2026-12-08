package org.blsys.zyzstp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.blsys.zyzstp.entity.Syndrome;
import org.blsys.zyzstp.mapper.SyndromeMapper;
import org.blsys.zyzstp.service.SyndromeService;
import org.springframework.stereotype.Service;

/**
 * 证型业务层实现
 */
@Service
public class SyndromeServiceImpl extends ServiceImpl<SyndromeMapper, Syndrome> implements SyndromeService {
}
