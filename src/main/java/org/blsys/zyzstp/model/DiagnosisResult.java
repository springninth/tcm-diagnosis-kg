package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisResult {
    private List<String> selectedSymptoms;
    private List<SyndromeScore> allScores;
    private List<SyndromeScore> diagnosedSyndromes;
    private List<String> diagnosedPatterns;
}
