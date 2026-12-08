package org.blsys.zyzstp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.blsys.zyzstp.entity.Syndrome;

/**
 * 证型数据访问层
 */
@Mapper
public interface SyndromeMapper extends BaseMapper<Syndrome> {
}
