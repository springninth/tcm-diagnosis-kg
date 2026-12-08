package org.blsys.zyzstp.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.model.DiagnosisResult;
import org.blsys.zyzstp.model.DashboardOverview;
import org.blsys.zyzstp.model.FrequencyStat;
import org.blsys.zyzstp.model.HealthLogEntry;
import org.blsys.zyzstp.model.InterventionAdvice;
import org.blsys.zyzstp.model.SyndromeScore;
import org.blsys.zyzstp.model.TrendData;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserHealthLogService {

    private final DiagnosisService diagnosisService;
    private final ObjectMapper objectMapper;

    private List<HealthLogEntry> healthLogs = new ArrayList<>();
    private static final String LOG_FILE = "user_health_logs.json";

    // 干预建议模板库
    private static final Map<String, InterventionAdvice> INTERVENTION_TEMPLATES = new HashMap<>();

    @PostConstruct
    public void init() {
        objectMapper.registerModule(new JavaTimeModule());
        loadLogsFromFile();
        initInterventionTemplates();

        // 如果没有数据，生成30天的模拟数据
        if (healthLogs.isEmpty()) {
            generateMockData();
        }
    }

    private void initInterventionTemplates() {
        // 痰热壅肺证
        INTERVENTION_TEMPLATES.put("痰热壅肺", new InterventionAdvice(
                "痰热壅肺",
                "宜清淡饮食，多食清热化痰之品，如白萝卜、梨、冬瓜、丝瓜、荸荠、藕等。",
                "保持室内通风凉爽，避免闷热环境。保证充足睡眠，避免熬夜伤阴。",
                "推荐八段锦、太极拳等柔和运动，避免剧烈运动加重气喘。可练习呼吸吐纳法。",
                "可选肺俞穴、尺泽穴、丰隆穴，每日按揉3-5分钟，有助清热化痰。",
                List.of("白萝卜", "梨", "冬瓜", "丝瓜", "荸荠", "藕", "绿豆", "薏米"),
                List.of("辛辣刺激食物", "油腻食物", "羊肉", "煎炸食品", "烟酒")
        ));

        // 痰湿阻肺证
        INTERVENTION_TEMPLATES.put("痰湿阻肺", new InterventionAdvice(
                "痰湿阻肺",
                "宜健脾化湿，多食薏米、赤小豆、山药、茯苓、陈皮等祛湿食材。",
                "注意保暖防潮，避免居住潮湿环境。适当晒太阳，衣着保持干爽。",
                "推荐散步、慢跑等有氧运动，促进气血运行。避免久坐不动。",
                "可选足三里、丰隆穴、中脘穴，每日艾灸或按揉，健脾祛湿化痰。",
                List.of("薏米", "赤小豆", "山药", "茯苓", "陈皮", "生姜", "芡实"),
                List.of("生冷食物", "甜腻食品", "奶制品", "油腻食物")
        ));

        // 肺脾气虚证
        INTERVENTION_TEMPLATES.put("肺脾气虚", new InterventionAdvice(
                "肺脾气虚",
                "宜温补脾胃，多食山药、莲子、芡实、大枣、黄芪粥等益气健脾之品。",
                "注意保暖，尤其是背部和腹部。避免过度劳累，作息规律，早睡早起。",
                "运动宜循序渐进，从散步开始，逐步增加运动量。推荐五禽戏中的鸟戏。",
                "可选足三里、脾俞穴、肺俞穴、关元穴，温灸或按揉，补气温阳。",
                List.of("山药", "莲子", "芡实", "大枣", "黄芪", "党参", "粳米", "鸡肉"),
                List.of("生冷寒凉", "油腻难消化食物", "过度劳累")
        ));

        // 肺肾气虚证
        INTERVENTION_TEMPLATES.put("肺肾气虚", new InterventionAdvice(
                "肺肾气虚",
                "宜补肾益肺，多食黑芝麻、核桃、枸杞、山药、芡实、核桃粥等。",
                "注意腰部保暖，避免受寒。节制房事，保证充足睡眠，避免熬夜。",
                "推荐太极拳、八段锦，特别是两手攀足固肾腰动作，每日坚持练习。",
                "可选肾俞穴、肺俞穴、气海穴、太溪穴，温灸或按揉，补肾纳气。",
                List.of("黑芝麻", "核桃", "枸杞", "山药", "芡实", "黑豆", "海参"),
                List.of("寒凉食物", "过度劳累", "熬夜", "剧烈运动")
        ));

        // 肺肾气阴两虚证
        INTERVENTION_TEMPLATES.put("肺肾气阴两虚", new InterventionAdvice(
                "肺肾气阴两虚",
                "宜益气养阴，多食银耳、百合、枸杞、山药、莲子、梨、蜂蜜等滋阴之品。",
                "避免干燥环境，可使用加湿器。保持心情舒畅，避免情绪激动。午间可适当小憩。",
                "推荐静坐、冥想、柔和的呼吸练习，避免大汗淋漓的运动。",
                "可选太溪穴、三阴交、肺俞穴、膏肓穴，轻揉或艾灸，养阴益气。",
                List.of("银耳", "百合", "枸杞", "山药", "莲子", "梨", "蜂蜜", "鸭肉"),
                List.of("辛辣燥热", "煎炸烧烤", "过度运动", "熬夜伤阴")
        ));
    }

    private void loadLogsFromFile() {
        try {
            File file = new File(LOG_FILE);
            if (file.exists()) {
                healthLogs = objectMapper.readValue(file, new TypeReference<List<HealthLogEntry>>() {});
                log.info("Loaded {} health logs from file", healthLogs.size());
            }
        } catch (IOException e) {
            log.error("Failed to load health logs from file", e);
            healthLogs = new ArrayList<>();
        }
    }

    private void saveLogsToFile() {
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(LOG_FILE), healthLogs);
            log.info("Saved {} health logs to file", healthLogs.size());
        } catch (IOException e) {
            log.error("Failed to save health logs to file", e);
        }
    }

    public void generateMockData() {
        healthLogs.clear();
        List<String> allSymptoms = diagnosisService.getAllSymptoms();
        Random random = new Random(42); // 固定种子，保证可重复

        LocalDate today = LocalDate.now();

        for (int i = 29; i >= 0; i--) {
            LocalDate date = today.minusDays(i);

            // 随机选择2-4个症状
            int symptomCount = 2 + random.nextInt(3);
            List<String> selectedSymptoms = new ArrayList<>();
            for (int j = 0; j < symptomCount; j++) {
                String symptom = allSymptoms.get(random.nextInt(allSymptoms.size()));
                if (!selectedSymptoms.contains(symptom)) {
                    selectedSymptoms.add(symptom);
                }
            }

            // 调用诊断服务计算
            DiagnosisResult diagnosis = diagnosisService.diagnose(selectedSymptoms);

            // 找出主要证型（得分最高的）
            String primarySyndrome = diagnosis.getDiagnosedSyndromes().isEmpty()
                    ? "未见明显证型"
                    : diagnosis.getDiagnosedSyndromes().get(0).getSyndromeName();

            // 计算严重程度得分（取前3个证素得分之和）
            double severityScore = diagnosis.getAllScores().stream()
                    .limit(3)
                    .mapToDouble(SyndromeScore::getScore)
                    .sum();

            String mockPatientName = "患者" + (random.nextInt(5) + 1); // 生成5个不同患者的模拟数据

            HealthLogEntry entry = new HealthLogEntry(
                    date,
                    selectedSymptoms,
                    primarySyndrome,
                    Math.round(severityScore * 10.0) / 10.0,
                    diagnosis.getAllScores(),
                    diagnosis.getDiagnosedPatterns(),
                    mockPatientName
            );

            healthLogs.add(entry);
        }

        saveLogsToFile();
        log.info("Generated 30 days of mock health data");
    }

    /**
     * 为指定患者生成30天模拟数据
     */
    public void generateMockDataForPatient(String patientName) {
        // 先删除该患者的所有历史记录
        healthLogs.removeIf(e -> patientName.equals(e.getPatientName()));
        
        List<String> allSymptoms = diagnosisService.getAllSymptoms();
        Random random = new Random(patientName.hashCode()); // 使用患者名作为种子，保证同一患者数据一致

        LocalDate today = LocalDate.now();

        for (int i = 29; i >= 0; i--) {
            LocalDate date = today.minusDays(i);

            // 随机选择2-4个症状
            int symptomCount = 2 + random.nextInt(3);
            List<String> selectedSymptoms = new ArrayList<>();
            for (int j = 0; j < symptomCount; j++) {
                String symptom = allSymptoms.get(random.nextInt(allSymptoms.size()));
                if (!selectedSymptoms.contains(symptom)) {
                    selectedSymptoms.add(symptom);
                }
            }

            // 调用诊断服务计算
            DiagnosisResult diagnosis = diagnosisService.diagnose(selectedSymptoms);

            // 找出主要证型（得分最高的）
            String primarySyndrome = diagnosis.getDiagnosedSyndromes().isEmpty()
                    ? "未见明显证型"
                    : diagnosis.getDiagnosedSyndromes().get(0).getSyndromeName();

            // 计算严重程度得分（取前3个证素得分之和）
            double severityScore = diagnosis.getAllScores().stream()
                    .limit(3)
                    .mapToDouble(SyndromeScore::getScore)
                    .sum();

            HealthLogEntry entry = new HealthLogEntry(
                    date,
                    selectedSymptoms,
                    primarySyndrome,
                    Math.round(severityScore * 10.0) / 10.0,
                    diagnosis.getAllScores(),
                    diagnosis.getDiagnosedPatterns(),
                    patientName
            );

            healthLogs.add(entry);
        }

        saveLogsToFile();
        log.info("Generated 30 days of mock health data for patient: {}", patientName);
    }

    public HealthLogEntry addCheckIn(List<String> symptoms, String patientName) {
        DiagnosisResult diagnosis = diagnosisService.diagnose(symptoms);

        String primarySyndrome = diagnosis.getDiagnosedSyndromes().isEmpty()
                ? "未见明显证型"
                : diagnosis.getDiagnosedSyndromes().get(0).getSyndromeName();

        double severityScore = diagnosis.getAllScores().stream()
                .limit(3)
                .mapToDouble(SyndromeScore::getScore)
                .sum();

        String actualPatientName = (patientName != null && !patientName.isEmpty()) ? patientName : "默认患者";

        HealthLogEntry entry = new HealthLogEntry(
                LocalDate.now(),
                symptoms,
                primarySyndrome,
                Math.round(severityScore * 10.0) / 10.0,
                diagnosis.getAllScores(),
                diagnosis.getDiagnosedPatterns(),
                actualPatientName
        );

        // 如果该患者今天已有记录，先删除旧的
        healthLogs.removeIf(e -> e.getDate().equals(LocalDate.now()) 
                && actualPatientName.equals(e.getPatientName()));
        healthLogs.add(entry);

        saveLogsToFile();
        log.info("Added new check-in for patient {} on {}", actualPatientName, entry.getDate());

        return entry;
    }

    public TrendData get30DayTrend(String patientName) {
        String actualPatientName = (patientName != null && !patientName.isEmpty()) ? patientName : "默认患者";
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(29);

        // 获取指定患者最近30天的数据，按日期排序
        List<HealthLogEntry> recentLogs = healthLogs.stream()
                .filter(e -> actualPatientName.equals(e.getPatientName()))
                .filter(e -> !e.getDate().isBefore(startDate))
                .sorted(Comparator.comparing(HealthLogEntry::getDate))
                .collect(Collectors.toList());

        List<String> dates = new ArrayList<>();
        List<String> primarySymptoms = new ArrayList<>();
        List<Double> severityScores = new ArrayList<>();
        List<TrendData.TrendPoint> trendPoints = new ArrayList<>();

        for (HealthLogEntry entry : recentLogs) {
            String dateStr = entry.getDate().toString();
            String primarySymptom = entry.getSymptoms().isEmpty() ? "无" : entry.getSymptoms().get(0);

            dates.add(dateStr);
            primarySymptoms.add(primarySymptom);
            severityScores.add(entry.getSeverityScore());
            trendPoints.add(new TrendData.TrendPoint(
                    dateStr,
                    primarySymptom,
                    entry.getSeverityScore(),
                    entry.getPrimarySyndrome()
            ));
        }

        return new TrendData(dates, primarySymptoms, severityScores, trendPoints);
    }

    public InterventionAdvice getInterventionAdvice(String syndromeName) {
        if (syndromeName == null || syndromeName.isEmpty()) {
            return getDefaultAdvice();
        }

        // 尝试匹配模板
        for (Map.Entry<String, InterventionAdvice> entry : INTERVENTION_TEMPLATES.entrySet()) {
            if (syndromeName.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        return getDefaultAdvice();
    }

    public InterventionAdvice getTodayIntervention(String patientName) {
        HealthLogEntry today = getTodayEntry(patientName);
        if (today == null) {
            return getDefaultAdvice();
        }
        return getInterventionAdvice(today.getPrimarySyndrome());
    }

    private InterventionAdvice getDefaultAdvice() {
        return new InterventionAdvice(
                "一般调理",
                "保持均衡饮食，多食新鲜蔬果，少食油腻辛辣。",
                "规律作息，保证充足睡眠，避免熬夜。适当进行户外活动，呼吸新鲜空气。",
                "推荐散步、慢跑、太极拳等有氧运动，每周3-5次，每次30分钟。",
                "日常可按揉足三里穴，有助增强免疫力。",
                List.of("新鲜蔬果", "全谷物", "优质蛋白"),
                List.of("油腻食物", "辛辣刺激", "烟酒")
        );
    }

    public HealthLogEntry getTodayEntry(String patientName) {
        String actualPatientName = (patientName != null && !patientName.isEmpty()) ? patientName : "默认患者";
        LocalDate today = LocalDate.now();
        return healthLogs.stream()
                .filter(e -> actualPatientName.equals(e.getPatientName()))
                .filter(e -> e.getDate().equals(today))
                .findFirst()
                .orElse(null);
    }

    public DashboardOverview getOverview(String patientName) {
        String actualPatientName = (patientName != null && !patientName.isEmpty()) ? patientName : "默认患者";

        // 筛选该患者的记录
        List<HealthLogEntry> patientLogs = healthLogs.stream()
                .filter(e -> actualPatientName.equals(e.getPatientName()))
                .collect(Collectors.toList());

        int totalCheckIns = patientLogs.size();

        // 计算连续打卡天数
        int currentStreak = calculateStreak(actualPatientName);

        // 计算平均严重程度
        double averageSeverity = patientLogs.stream()
                .mapToDouble(HealthLogEntry::getSeverityScore)
                .average()
                .orElse(0.0);

        // 今日状态
        HealthLogEntry today = getTodayEntry(actualPatientName);
        String todayStatus = today == null ? "未打卡" : today.getPrimarySyndrome();

        // 统计高频症状
        Map<String, Integer> symptomFreq = new HashMap<>();
        for (HealthLogEntry entry : patientLogs) {
            for (String symptom : entry.getSymptoms()) {
                symptomFreq.merge(symptom, 1, Integer::sum);
            }
        }
        List<FrequencyStat> topSymptoms = symptomFreq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .map(e -> new FrequencyStat(
                        e.getKey(),
                        e.getValue(),
                        totalCheckIns > 0 ? Math.round(e.getValue() * 100.0 / totalCheckIns * 10.0) / 10.0 : 0.0
                ))
                .collect(Collectors.toList());

        // 统计高频证素
        Map<String, Integer> syndromeFreq = new HashMap<>();
        for (HealthLogEntry entry : patientLogs) {
            if (!entry.getPrimarySyndrome().equals("未见明显证型")) {
                syndromeFreq.merge(entry.getPrimarySyndrome(), 1, Integer::sum);
            }
        }
        List<FrequencyStat> topSyndromes = syndromeFreq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .map(e -> new FrequencyStat(
                        e.getKey(),
                        e.getValue(),
                        totalCheckIns > 0 ? Math.round(e.getValue() * 100.0 / totalCheckIns * 10.0) / 10.0 : 0.0
                ))
                .collect(Collectors.toList());

        return new DashboardOverview(
                totalCheckIns,
                currentStreak,
                Math.round(averageSeverity * 10.0) / 10.0,
                todayStatus,
                topSymptoms,
                topSyndromes
        );
    }

    private int calculateStreak(String patientName) {
        List<HealthLogEntry> patientLogs = healthLogs.stream()
                .filter(e -> patientName.equals(e.getPatientName()))
                .collect(Collectors.toList());

        if (patientLogs.isEmpty()) return 0;

        LocalDate today = LocalDate.now();
        int streak = 0;

        // 从今天往前检查
        for (int i = 0; i <= 365; i++) {
            LocalDate checkDate = today.minusDays(i);
            final LocalDate targetDate = checkDate;

            boolean hasRecord = patientLogs.stream()
                    .anyMatch(e -> e.getDate().equals(targetDate));

            if (hasRecord) {
                streak++;
            } else if (i > 0) { // 今天没打卡不算断，但从昨天开始没打卡就断了
                break;
            }
        }

        return streak;
    }

    public List<HealthLogEntry> getAllLogs() {
        return new ArrayList<>(healthLogs);
    }

    public void clearAllLogs() {
        healthLogs.clear();
        saveLogsToFile();
    }
}
