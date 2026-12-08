package org.blsys.zyzstp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.blsys.zyzstp.entity.Symptom;
import org.blsys.zyzstp.mapper.SymptomMapper;
import org.blsys.zyzstp.service.SymptomService;
import org.springframework.stereotype.Service;

/**
 * 症状业务层实现
 */
@Service
public class SymptomServiceImpl extends ServiceImpl<SymptomMapper, Symptom> implements SymptomService {
}
