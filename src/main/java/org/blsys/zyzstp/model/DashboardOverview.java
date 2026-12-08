package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverview {
    private int totalCheckIns;
    private int currentStreak;
    private double averageSeverity;
    private String todayStatus;
    private List<FrequencyStat> topSymptoms;
    private List<FrequencyStat> topSyndromes;
}
