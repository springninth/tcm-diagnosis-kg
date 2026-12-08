package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HealthLogEntry {
    private LocalDate date;
    private List<String> symptoms;
    private String primarySyndrome;
    private double severityScore;
    private List<SyndromeScore> allScores;
    private List<String> diagnosedPatterns;
    private String patientName; // 患者姓名，用于区分不同患者的数据
}
