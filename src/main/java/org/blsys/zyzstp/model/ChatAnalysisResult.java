package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatAnalysisResult {
    private String response;
    private List<String> extractedSymptoms;
    private List<String> suggestedQuestions;
    private boolean readyForDiagnosis;
}
