package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("simulation_case")
public class SimulationCase {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("case_code")
    private String caseCode;

    @TableField("case_name")
    private String caseName;

    @TableField("standard_pattern")
    private String standardPattern;

    @TableField("standard_symptoms")
    private String standardSymptoms;

    @TableField("patient_complaint")
    private String patientComplaint;

    private Integer difficulty;

    private String category;

    private String tags;

    @TableField("source_case_id")
    private Long sourceCaseId;

    @TableField("is_published")
    private Integer published;

    @TableField("created_by")
    private Long createdBy;

    @TableLogic
    private Integer deleted;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
