package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendData {
    private List<String> dates;
    private List<String> primarySymptoms;
    private List<Double> severityScores;
    private List<TrendPoint> trendPoints;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        private String date;
        private String primarySymptom;
        private double severityScore;
        private String primarySyndrome;
    }
}
