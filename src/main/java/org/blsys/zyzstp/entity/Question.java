package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("question_type")
    private String questionType;

    private String stem;

    private String options;

    @TableField("correct_answer")
    private String correctAnswer;

    private String analysis;

    private Integer difficulty;

    @TableField("knowledge_points")
    private String knowledgePoints;

    private String syndrome;

    @TableField("created_by")
    private Long createdBy;

    @TableLogic
    private Integer deleted;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
