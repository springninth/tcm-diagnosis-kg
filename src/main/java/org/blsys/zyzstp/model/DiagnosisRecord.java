package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.blsys.zyzstp.vo.SyndromeScoreVO;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisRecord {
    private String id;
    private String patientName;
    private String patientIdCard; // 患者身份证号
    private String patientPhone;  // 患者电话
    private Integer patientAge;
    private String patientGender;
    private String chiefComplaint;
    private String doctorName;
    private List<String> symptoms;
    private String diagnosisResult; // 主要证型
    private Double score; // 证候得分
    private String pattern; // 证型分类
    private String treatment;
    private String prescription;
    private String caseNo;
    private LocalDateTime createTime;
    private List<SyndromeScoreVO> allScores; // 所有证素得分
    private List<String> diagnosedPatterns; // 诊断出的所有证型
}
