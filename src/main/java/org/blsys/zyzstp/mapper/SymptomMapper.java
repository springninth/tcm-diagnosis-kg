package org.blsys.zyzstp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.blsys.zyzstp.entity.Symptom;

/**
 * 症状数据访问层
 */
@Mapper
public interface SymptomMapper extends BaseMapper<Symptom> {
}
