package org.blsys.zyzstp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("medical_case")
public class MedicalCase {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("case_no")
    private String caseNo;

    @TableField("patient_name")
    private String patientName;

    @TableField("patient_id_hash")
    private String patientIdHash;

    @TableField("patient_phone")
    private String patientPhone;

    @TableField("patient_age")
    private Integer patientAge;

    @TableField("patient_gender")
    private String patientGender;

    @TableField("chief_complaint")
    private String chiefComplaint;

    private String symptoms;

    @TableField("diagnosis_result")
    private String diagnosisResult;

    @TableField("diagnosed_patterns")
    private String diagnosedPatterns;

    @TableField("all_scores")
    private String allScores;

    private String treatment;

    private String prescription;

    @TableField("doctor_id")
    private Long doctorId;

    @TableField("doctor_name")
    private String doctorName;

    @TableField("visit_time")
    private LocalDateTime visitTime;

    @TableField("is_simulation")
    private Integer simulation;

    @TableLogic
    private Integer deleted;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
