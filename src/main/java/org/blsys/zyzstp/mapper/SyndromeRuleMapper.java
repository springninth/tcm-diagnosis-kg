package org.blsys.zyzstp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.blsys.zyzstp.entity.SyndromeRule;

/**
 * 证候规则数据访问层
 */
@Mapper
public interface SyndromeRuleMapper extends BaseMapper<SyndromeRule> {
}
