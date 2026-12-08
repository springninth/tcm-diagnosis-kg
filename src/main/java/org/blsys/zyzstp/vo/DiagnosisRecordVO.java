package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 诊断记录视图对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisRecordVO {
    
    private Long id;
    private String caseNo;
    private String patientName;
    private String patientPhone;
    private Integer patientAge;
    private String patientGender;
    private String chiefComplaint;
    private List<String> symptoms;
    private String diagnosisResult;
    private String pattern;
    private Double score;
    private List<SyndromeScoreVO> allScores;
    private List<String> diagnosedPatterns;
    private String treatment;
    private String prescription;
    private String doctorName;
    private LocalDateTime visitTime;
    private Boolean isSimulation;
}
