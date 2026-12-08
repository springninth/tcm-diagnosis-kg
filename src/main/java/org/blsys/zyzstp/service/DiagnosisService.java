package org.blsys.zyzstp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.model.DiagnosisResult;
import org.blsys.zyzstp.model.SyndromeScore;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosisService {

    private final DataEngine dataEngine;
    private static final double DIAGNOSIS_THRESHOLD = 14.0;

    public DiagnosisResult diagnose(List<String> selectedSymptoms) {
        if (selectedSymptoms == null || selectedSymptoms.isEmpty()) {
            throw new IllegalArgumentException("症状列表不能为空");
        }

        Map<String, Double> syndromeScores = new HashMap<>();
        
        for (String syndrome : dataEngine.getAllSyndromes()) {
            syndromeScores.put(syndrome, 0.0);
        }

        for (String symptom : selectedSymptoms) {
            Map<String, Double> scores = dataEngine.getSymptomSyndromeMatrix().get(symptom);
            if (scores != null) {
                scores.forEach((syndrome, score) -> 
                    syndromeScores.merge(syndrome, score, Double::sum)
                );
            } else {
                log.warn("Symptom not found in matrix: {}", symptom);
            }
        }

        List<SyndromeScore> allScores = syndromeScores.entrySet().stream()
                .map(entry -> new SyndromeScore(
                    entry.getKey(), 
                    entry.getValue(), 
                    entry.getValue() > DIAGNOSIS_THRESHOLD
                ))
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .collect(Collectors.toList());

        List<SyndromeScore> diagnosedSyndromes = allScores.stream()
                .limit(3)
                .map(s -> new SyndromeScore(s.getSyndromeName(), s.getScore(), true))
                .collect(Collectors.toList());

        // 获取证型（从症状-证型映射）
        List<String> diagnosedPatterns = getDiagnosedPatterns(selectedSymptoms);

        log.info("Diagnosis completed: {} symptoms -> {} diagnosed syndromes", 
                selectedSymptoms.size(), diagnosedSyndromes.size());

        return new DiagnosisResult(selectedSymptoms, allScores, diagnosedSyndromes, diagnosedPatterns);
    }

    private List<String> getDiagnosedPatterns(List<String> selectedSymptoms) {
        Map<String, Set<String>> mapping = dataEngine.getSyndromePatternMapping();
        Map<String, Integer> patternFrequency = new HashMap<>();
        
        // 统计每个证型被多少个症状对应
        for (String symptomName : selectedSymptoms) {
            String normalizedSyndrome = normalizeSyndrome(symptomName);
            Set<String> patterns = mapping.get(normalizedSyndrome);
            
            if (patterns != null) {
                for (String pattern : patterns) {
                    patternFrequency.put(pattern, patternFrequency.getOrDefault(pattern, 0) + 1);
                }
            }
        }
        
        // 按频率排序，找出最高频的证型
        List<Map.Entry<String, Integer>> sortedPatterns = patternFrequency.entrySet()
                .stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList());

        // 检查是否有证型被超过5个症状对应
        boolean hasHighFrequencyPattern = sortedPatterns.stream()
                .anyMatch(entry -> entry.getValue() >= 5);

        List<String> topPatterns;
        
        if (hasHighFrequencyPattern) {
            // 如果有证型被超过5个症状对应，选择对应最多的前3个
            topPatterns = sortedPatterns.stream()
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
        } else {
            // 否则，只选择被超过2个症状对应的证型，最多取前3个
            topPatterns = sortedPatterns.stream()
                    .filter(entry -> entry.getValue() >= 2)
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            
            // 如果没有证型被超过2个症状对应，则选择频率最高的前3个
            if (topPatterns.isEmpty()) {
                topPatterns = sortedPatterns.stream()
                        .limit(3)
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toList());
            }
        }
        
        return topPatterns;
    }

    private String normalizeSyndrome(String syndrome) {
        if (syndrome == null) {
            return "";
        }
        String s = syndrome.trim();
        if (s.equals("气喘")) {
            return "喘息";
        }
        return s;
    }

    public List<String> getAllSymptoms() {
        return dataEngine.getAllSymptoms();
    }

    public List<String> getAllSyndromes() {
        return dataEngine.getAllSyndromes();
    }
}
