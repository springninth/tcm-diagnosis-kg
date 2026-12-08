package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 证型实体类
 * 对应数据库表: syndrome
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("syndrome")
public class Syndrome {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("syndrome_code")
    private String syndromeCode;

    @TableField("syndrome_name")
    private String syndromeName;

    @TableField("syndrome_type")
    private String syndromeType;

    private String description;

    private String treatment;

    private String prescription;

    @TableField("common_patterns")
    private String commonPatterns;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
