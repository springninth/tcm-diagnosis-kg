package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("exam_record")
public class ExamRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("paper_id")
    private Long paperId;

    @TableField("student_id")
    private Long studentId;

    private String answers;

    private BigDecimal score;

    @TableField("correct_count")
    private Integer correctCount;

    @TableField("total_count")
    private Integer totalCount;

    @TableField("weak_points")
    private String weakPoints;

    @TableField("spend_time")
    private Integer spendTime;

    private String status;

    @TableField("submit_time")
    private LocalDateTime submitTime;

    @TableField("create_time")
    private LocalDateTime createTime;
}
