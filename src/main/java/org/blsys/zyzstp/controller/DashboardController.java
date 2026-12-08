package org.blsys.zyzstp.controller;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.*;
import org.blsys.zyzstp.service.DataStorageService;
import org.blsys.zyzstp.service.UserHealthLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 中医馆云平台数据大屏控制器
 * 提供实时统计接口，数据来源于 DataStorageService 内存数据库
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DashboardController {

    private final DataStorageService dataStorageService;
    private final UserHealthLogService userHealthLogService;

    /**
     * 获取过去7天每天的接诊数量趋势（用于大屏折线图）
     * 合并诊断记录和患者打卡数据
     */
    @GetMapping("/trend")
    public ApiResponse<TrendVO> get7DayTrend(@RequestParam(required = false) String doctorName) {
        try {
            // 获取诊断记录趋势
            Map<String, Long> trendData = new HashMap<>(dataStorageService.get7DayTrend(doctorName));



            // 获取患者打卡记录趋势（最近7天）
            List<HealthLogEntry> allLogs = userHealthLogService.getAllLogs();
            LocalDate today = LocalDate.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
            
            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                String dateKey = date.format(formatter);
                
                // 统计该日期的打卡数量
                long checkInCount = allLogs.stream()
                        .filter(e -> e.getDate().equals(date))
                        .count();
                
                // 合并数据
                trendData.merge(dateKey, checkInCount, Long::sum);
            }

            // 排序日期
            List<String> sortedDates = trendData.keySet().stream()
                    .sorted()
                    .collect(Collectors.toList());
            
            TrendVO vo = new TrendVO();
            vo.setDates(sortedDates);
            vo.setCounts(sortedDates.stream().map(trendData::get).collect(Collectors.toList()));

            return ApiResponse.success(vo);
        } catch (Exception e) {
            return ApiResponse.error("获取趋势数据失败: " + e.getMessage());
        }
    }

    /**
     * 统计不同证型的占比分布（用于大屏饼图）
     * 合并诊断记录和患者打卡数据
     */
    @GetMapping("/pattern-stats")
    public ApiResponse<List<PatternStatVO>> getPatternStats(@RequestParam(required = false) String doctorName) {
        try {
            // 获取诊断记录的证型统计
            Map<String, Long> stats = new HashMap<>(dataStorageService.getPatternStats(doctorName));
            
            // 获取患者打卡记录的证型统计
            List<HealthLogEntry> allLogs = userHealthLogService.getAllLogs();
            Map<String, Long> checkInStats = allLogs.stream()
                    .collect(Collectors.groupingBy(
                            HealthLogEntry::getPrimarySyndrome,
                            Collectors.counting()
                    ));
            
            // 合并数据
            checkInStats.forEach((key, value) -> stats.merge(key, value, Long::sum));

            List<PatternStatVO> result = stats.entrySet().stream()
                    .map(e -> new PatternStatVO(e.getKey(), e.getValue()))
                    .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                    .collect(Collectors.toList());

            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error("获取证型统计失败: " + e.getMessage());
        }
    }

    /**
     * 获取数据大屏概览数据
     */
    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewVO> getOverview(@RequestParam(required = false) String doctorName) {
        try {
            DashboardOverviewVO vo = new DashboardOverviewVO();

            // 今日接诊数
            vo.setTodayCount(dataStorageService.getTodayCount(doctorName));

            // 总接诊数
            vo.setTotalCount(dataStorageService.getTotalCount(doctorName));

            // 高频症状TOP5
            List<Map.Entry<String, Long>> topSymptoms = dataStorageService.getTopSymptoms(5, doctorName);
            vo.setTopSymptoms(topSymptoms.stream()
                    .map(e -> new FrequencyStat(e.getKey(), e.getValue().intValue(), 0))
                    .collect(Collectors.toList()));

            // 获取7天趋势计算平均接诊量
            Map<String, Long> trend = dataStorageService.get7DayTrend(doctorName);
            double avgCount = trend.values().stream()
                    .mapToLong(Long::longValue)
                    .average()
                    .orElse(0);
            vo.setAvgDailyCount(Math.round(avgCount * 10) / 10.0);

            // 最近接诊记录
            vo.setRecentRecords(dataStorageService.getRecentRecords(5));

            return ApiResponse.success(vo);
        } catch (Exception e) {
            return ApiResponse.error("获取概览数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有接诊记录
     */
    @GetMapping("/records")
    public ApiResponse<List<DiagnosisRecord>> getAllRecords(@RequestParam(required = false) String doctorName) {
        try {
            List<DiagnosisRecord> records;
            if (doctorName != null && !doctorName.isEmpty()) {
                records = dataStorageService.getRecordsByDoctor(doctorName);
            } else {
                records = dataStorageService.getAllRecords();
            }
            return ApiResponse.success(records);
        } catch (Exception e) {
            return ApiResponse.error("获取记录失败: " + e.getMessage());
        }
    }

    // ==================== 患者监测旧接口（COPD功能）====================

    /**
     * 今日打卡 - 接收患者今天的症状，计算并保存记录
     */
    @PostMapping("/checkin")
    public ApiResponse<HealthLogEntry> checkIn(
            @RequestBody List<String> symptoms,
            @RequestParam(required = false) String patientName) {
        try {
            if (symptoms == null || symptoms.isEmpty()) {
                return ApiResponse.error("请至少选择一个症状");
            }
            HealthLogEntry entry = userHealthLogService.addCheckIn(symptoms, patientName);
            return ApiResponse.success(entry);
        } catch (Exception e) {
            return ApiResponse.error("打卡失败: " + e.getMessage());
        }
    }

    /**
     * 获取过去30天的健康趋势数据（患者监测）
     */
    @GetMapping("/trend-old")
    public ApiResponse<TrendData> get30DayTrendOld(@RequestParam(required = false) String patientName) {
        try {
            TrendData trendData = userHealthLogService.get30DayTrend(patientName);
            return ApiResponse.success(trendData);
        } catch (Exception e) {
            return ApiResponse.error("获取趋势数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取今日的AI调理建议
     */
    @GetMapping("/intervention")
    public ApiResponse<InterventionAdvice> getTodayIntervention(@RequestParam(required = false) String patientName) {
        try {
            InterventionAdvice advice = userHealthLogService.getTodayIntervention(patientName);
            return ApiResponse.success(advice);
        } catch (Exception e) {
            return ApiResponse.error("获取干预建议失败: " + e.getMessage());
        }
    }

    /**
     * 根据指定证型获取干预建议
     */
    @GetMapping("/intervention/{syndromeName}")
    public ApiResponse<InterventionAdvice> getInterventionBySyndrome(@PathVariable String syndromeName) {
        try {
            InterventionAdvice advice = userHealthLogService.getInterventionAdvice(syndromeName);
            return ApiResponse.success(advice);
        } catch (Exception e) {
            return ApiResponse.error("获取干预建议失败: " + e.getMessage());
        }
    }

    /**
     * 获取仪表盘概览数据（旧版）
     */
    @GetMapping("/overview-old")
    public ApiResponse<DashboardOverview> getOverviewOld(@RequestParam(required = false) String patientName) {
        try {
            DashboardOverview overview = userHealthLogService.getOverview(patientName);
            return ApiResponse.success(overview);
        } catch (Exception e) {
            return ApiResponse.error("获取概览数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取今日打卡记录
     */
    @GetMapping("/today")
    public ApiResponse<HealthLogEntry> getTodayEntry(@RequestParam(required = false) String patientName) {
        try {
            HealthLogEntry entry = userHealthLogService.getTodayEntry(patientName);
            if (entry == null) {
                return ApiResponse.error("今日尚未打卡");
            }
            return ApiResponse.success(entry);
        } catch (Exception e) {
            return ApiResponse.error("获取今日记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有打卡记录
     */
    @GetMapping("/logs")
    public ApiResponse<List<HealthLogEntry>> getAllLogs() {
        try {
            List<HealthLogEntry> logs = userHealthLogService.getAllLogs();
            return ApiResponse.success(logs);
        } catch (Exception e) {
            return ApiResponse.error("获取记录失败: " + e.getMessage());
        }
    }

    /**
     * 重新生成30天模拟数据（调试用）
     */
    @PostMapping("/reset-mock-data")
    public ApiResponse<String> resetMockData(@RequestParam(required = false) String patientName) {
        try {
            String targetPatient = (patientName != null && !patientName.isEmpty()) ? patientName : "默认患者";
            userHealthLogService.generateMockDataForPatient(targetPatient);
            return ApiResponse.success("已为 " + targetPatient + " 生成30天模拟数据");
        } catch (Exception e) {
            return ApiResponse.error("重置数据失败: " + e.getMessage());
        }
    }

    // ==================== VO 类定义 ====================

    /**
     * 7天趋势数据VO
     */
    public static class TrendVO {
        private List<String> dates;     // 日期列表 MM-DD
        private List<Long> counts;      // 接诊数量

        public List<String> getDates() {
            return dates;
        }

        public void setDates(List<String> dates) {
            this.dates = dates;
        }

        public List<Long> getCounts() {
            return counts;
        }

        public void setCounts(List<Long> counts) {
            this.counts = counts;
        }
    }

    /**
     * 证型统计VO
     */
    public static class PatternStatVO {
        private String name;    // 证型名称
        private Long count;     // 出现次数

        public PatternStatVO() {
        }

        public PatternStatVO(String name, Long count) {
            this.name = name;
            this.count = count;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Long getCount() {
            return count;
        }

        public void setCount(Long count) {
            this.count = count;
        }
    }

    /**
     * 数据大屏概览VO
     */
    public static class DashboardOverviewVO {
        private long todayCount;           // 今日接诊数
        private long totalCount;           // 总接诊数
        private double avgDailyCount;      // 日均接诊数
        private List<FrequencyStat> topSymptoms;  // 高频症状TOP5
        private List<DiagnosisRecord> recentRecords; // 最近接诊记录

        public long getTodayCount() {
            return todayCount;
        }

        public void setTodayCount(long todayCount) {
            this.todayCount = todayCount;
        }

        public long getTotalCount() {
            return totalCount;
        }

        public void setTotalCount(long totalCount) {
            this.totalCount = totalCount;
        }

        public double getAvgDailyCount() {
            return avgDailyCount;
        }

        public void setAvgDailyCount(double avgDailyCount) {
            this.avgDailyCount = avgDailyCount;
        }

        public List<FrequencyStat> getTopSymptoms() {
            return topSymptoms;
        }

        public void setTopSymptoms(List<FrequencyStat> topSymptoms) {
            this.topSymptoms = topSymptoms;
        }

        public List<DiagnosisRecord> getRecentRecords() {
            return recentRecords;
        }

        public void setRecentRecords(List<DiagnosisRecord> recentRecords) {
            this.recentRecords = recentRecords;
        }
    }
}
