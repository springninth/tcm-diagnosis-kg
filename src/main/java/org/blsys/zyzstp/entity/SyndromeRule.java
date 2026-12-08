package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 证候规则实体类 - 症状与证型的关联权重
 * 对应数据库表: syndrome_rule
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("syndrome_rule")
public class SyndromeRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("symptom_id")
    private Long symptomId;

    @TableField("syndrome_id")
    private Long syndromeId;

    // 非持久化字段，用于关联查询
    @TableField(exist = false)
    private String symptomName;

    @TableField(exist = false)
    private String syndromeName;

    private BigDecimal weight;

    @TableField("evidence_type")
    private String evidenceType;

    @TableField("is_required")
    private Boolean isRequired;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
