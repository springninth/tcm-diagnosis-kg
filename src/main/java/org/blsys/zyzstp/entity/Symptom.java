package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 症状实体类
 * 对应数据库表: symptom
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("symptom")
public class Symptom {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("symptom_code")
    private String symptomCode;

    @TableField("symptom_name")
    private String symptomName;

    @TableField("symptom_type")
    private String symptomType;

    private String description;

    @TableField("question_text")
    private String questionText;

    @TableField("is_common")
    private Boolean isCommon;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
