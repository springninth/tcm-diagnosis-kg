package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("student_answer")
public class StudentAnswer {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("student_id")
    private Long studentId;

    @TableField("case_id")
    private Long caseId;

    @TableField("selected_symptoms")
    private String selectedSymptoms;

    @TableField("selected_pattern")
    private String selectedPattern;

    private BigDecimal score;

    @TableField("is_correct")
    private Integer isCorrect;

    private String feedback;

    @TableField("diagnosis_result")
    private String diagnosisResult;

    @TableField("spend_time")
    private Integer spendTime;

    @TableLogic
    private Integer deleted;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
