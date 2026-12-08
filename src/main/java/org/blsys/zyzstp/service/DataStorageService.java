package org.blsys.zyzstp.service;

import jakarta.annotation.PostConstruct;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.entity.MedicalCase;
import org.blsys.zyzstp.mapper.MedicalCaseMapper;
import org.blsys.zyzstp.model.DiagnosisRecord;
import org.blsys.zyzstp.model.User;
import org.blsys.zyzstp.security.UserContextHolder;
import org.blsys.zyzstp.vo.SyndromeScoreVO;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 全局单例动态内存数据库服务
 * 存储用户、接诊记录等数据
 */
@Slf4j
@Service
@DependsOn("databaseBootstrapService")
public class DataStorageService {
    private static final int BASELINE_CASE_COUNT = 18;

    private final MedicalCaseMapper medicalCaseMapper;
    private final ObjectMapper objectMapper;

    public DataStorageService(MedicalCaseMapper medicalCaseMapper, ObjectMapper objectMapper) {
        this.medicalCaseMapper = medicalCaseMapper;
        this.objectMapper = objectMapper;
    }

    // 用户存储
    private final Map<String, User> userStore = new ConcurrentHashMap<>();

    // 接诊记录存储
    private final List<DiagnosisRecord> diagnosisRecords = Collections.synchronizedList(new ArrayList<>());

    // ID生成器
    private final AtomicLong idGenerator = new AtomicLong(1);

    // 当前登录用户（简易会话管理）
    private final ThreadLocal<String> currentUser = new ThreadLocal<>();

    @PostConstruct
    public void init() {
        // 初始化内置账号
        userStore.put("admin", new User("admin", "admin123", "ADMIN", "系统管理员"));
        userStore.put("doctor1", new User("doctor1", "doctor123", "DOCTOR", "张医师"));
        log.info("DataStorageService initialized with {} users", userStore.size());
        ensureBaselineMedicalCases();
    }

    // ==================== 用户管理 ====================

    public User createUser(User user) {
        if (userStore.containsKey(user.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        user.setCreateTime(System.currentTimeMillis());
        user.setEnabled(true);
        userStore.put(user.getUsername(), user);
        log.info("Created user: {}", user.getUsername());
        return user;
    }

    public User updateUser(String username, User user) {
        if (!userStore.containsKey(username)) {
            throw new RuntimeException("用户不存在");
        }
        User existing = userStore.get(username);
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            existing.setPassword(user.getPassword());
        }
        if (user.getRealName() != null) {
            existing.setRealName(user.getRealName());
        }
        if (user.getPhone() != null) {
            existing.setPhone(user.getPhone());
        }
        if (user.getRole() != null) {
            existing.setRole(user.getRole());
        }
        if (user.getEnabled() != null) {
            existing.setEnabled(user.getEnabled());
        }
        log.info("Updated user: {}", username);
        return existing;
    }

    public void deleteUser(String username) {
        if ("admin".equals(username)) {
            throw new RuntimeException("不能删除管理员账号");
        }
        userStore.remove(username);
        log.info("Deleted user: {}", username);
    }

    public User getUser(String username) {
        return userStore.get(username);
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(userStore.values());
    }

    public User validateUser(String username, String password) {
        User user = userStore.get(username);
        if (user == null || !user.getEnabled()) {
            return null;
        }
        if (user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }

    // ==================== 接诊记录管理 ====================

    public DiagnosisRecord saveDiagnosisRecord(DiagnosisRecord record) {
        LocalDateTime now = LocalDateTime.now();
        if (record.getCreateTime() == null) {
            record.setCreateTime(now);
        }
        if (record.getDoctorName() == null || record.getDoctorName().isEmpty()) {
            record.setDoctorName(resolveCurrentDoctorName());
        }

        try {
            MedicalCase medicalCase = toMedicalCase(record);
            medicalCaseMapper.insert(medicalCase);
            record.setId(String.valueOf(medicalCase.getId()));
        } catch (Exception e) {
            log.warn("Persist medical_case failed, fallback to memory: {}", e.getMessage());
            record.setId(String.valueOf(idGenerator.getAndIncrement()));
        }

        diagnosisRecords.add(record);
        log.info("Saved diagnosis record: {} for patient: {}", record.getId(), record.getPatientName());
        return record;
    }

    public List<DiagnosisRecord> getAllRecords() {
        ensureBaselineMedicalCases();
        List<DiagnosisRecord> dbRecords = loadDbRecords(null);
        return dbRecords.isEmpty() ? new ArrayList<>(diagnosisRecords) : dbRecords;
    }

    public List<DiagnosisRecord> getRecordsByDoctor(String doctorName) {
        ensureBaselineMedicalCases();
        List<DiagnosisRecord> dbRecords = loadDbRecords(doctorName);
        if (!dbRecords.isEmpty()) {
            return dbRecords;
        }
        return diagnosisRecords.stream()
                .filter(r -> r.getDoctorName().equals(doctorName))
                .collect(Collectors.toList());
    }

    public List<DiagnosisRecord> getRecordsByDateRange(LocalDate start, LocalDate end) {
        return diagnosisRecords.stream()
                .filter(r -> {
                    LocalDate date = r.getCreateTime().toLocalDate();
                    return !date.isBefore(start) && !date.isAfter(end);
                })
                .collect(Collectors.toList());
    }

    public List<DiagnosisRecord> getRecentRecords(int limit) {
        List<DiagnosisRecord> dbRecords = getAllRecords();
        return dbRecords.stream()
                .sorted((a, b) -> b.getCreateTime().compareTo(a.getCreateTime()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    // ==================== 大屏统计接口 ====================

    /**
     * 获取过去7天每天的接诊数量
     */
    public Map<String, Long> get7DayTrend(String doctorFilter) {
        Map<String, Long> trend = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateStr = date.toString();

            long count = getAllRecords().stream()
                    .filter(r -> {
                        boolean dateMatch = r.getCreateTime().toLocalDate().equals(date);
                        if (doctorFilter != null && !doctorFilter.isEmpty()) {
                            return dateMatch && r.getDoctorName().equals(doctorFilter);
                        }
                        return dateMatch;
                    })
                    .count();

            trend.put(dateStr, count);
        }

        return trend;
    }

    /**
     * 统计不同证型的占比分布
     */
    public Map<String, Long> getPatternStats(String doctorFilter) {
        return getAllRecords().stream()
                .filter(r -> doctorFilter == null || doctorFilter.isEmpty()
                        || r.getDoctorName().equals(doctorFilter))
                .collect(Collectors.groupingBy(
                        r -> r.getPattern() != null ? r.getPattern() : "未分类",
                        Collectors.counting()
                ));
    }

    /**
     * 获取今日接诊数量
     */
    public long getTodayCount(String doctorFilter) {
        LocalDate today = LocalDate.now();
        return getAllRecords().stream()
                .filter(r -> {
                    boolean dateMatch = r.getCreateTime().toLocalDate().equals(today);
                    if (doctorFilter != null && !doctorFilter.isEmpty()) {
                        return dateMatch && r.getDoctorName().equals(doctorFilter);
                    }
                    return dateMatch;
                })
                .count();
    }

    /**
     * 获取总接诊数量
     */
    public long getTotalCount(String doctorFilter) {
        if (doctorFilter == null || doctorFilter.isEmpty()) {
            return getAllRecords().size();
        }
        return getAllRecords().stream()
                .filter(r -> r.getDoctorName().equals(doctorFilter))
                .count();
    }

    /**
     * 获取高频症状TOP5
     */
    public List<Map.Entry<String, Long>> getTopSymptoms(int limit, String doctorFilter) {
        Map<String, Long> symptomCount = new HashMap<>();

        getAllRecords().stream()
                .filter(r -> doctorFilter == null || doctorFilter.isEmpty()
                        || r.getDoctorName().equals(doctorFilter))
                .forEach(r -> {
                    if (r.getSymptoms() != null) {
                        r.getSymptoms().forEach(s ->
                                symptomCount.merge(s, 1L, Long::sum)
                        );
                    }
                });

        return symptomCount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    // ==================== 会话管理 ====================

    public void setCurrentUser(String username) {
        currentUser.set(username);
    }

    public String getCurrentUser() {
        return currentUser.get();
    }

    public void clearCurrentUser() {
        currentUser.remove();
    }

    private String resolveCurrentDoctorName() {
        String username = UserContextHolder.getUsername();
        if (username != null && !username.isEmpty()) {
            return username;
        }
        return currentUser.get() != null ? currentUser.get() : "system";
    }

    private MedicalCase toMedicalCase(DiagnosisRecord record) throws Exception {
        return toMedicalCase(record, null);
    }

    private MedicalCase toMedicalCase(DiagnosisRecord record, String caseNo) throws Exception {
        MedicalCase medicalCase = new MedicalCase();
        if (record.getId() != null && record.getId().matches("\\d+")) {
            medicalCase.setId(Long.valueOf(record.getId()));
        }
        medicalCase.setCaseNo(caseNo != null && !caseNo.isEmpty()
                ? caseNo
                : "CASE-" + System.currentTimeMillis() + "-" + Math.abs(Objects.hash(record.getPatientName(), record.getCreateTime())));
        medicalCase.setPatientName(record.getPatientName());
        medicalCase.setPatientIdHash(record.getPatientIdCard());
        medicalCase.setPatientPhone(record.getPatientPhone());
        medicalCase.setPatientAge(record.getPatientAge());
        medicalCase.setPatientGender(record.getPatientGender());
        medicalCase.setChiefComplaint(record.getChiefComplaint());
        medicalCase.setSymptoms(objectMapper.writeValueAsString(record.getSymptoms() != null ? record.getSymptoms() : Collections.emptyList()));
        medicalCase.setDiagnosisResult(record.getDiagnosisResult());
        medicalCase.setDiagnosedPatterns(objectMapper.writeValueAsString(record.getDiagnosedPatterns() != null ? record.getDiagnosedPatterns() : Collections.emptyList()));
        medicalCase.setAllScores(objectMapper.writeValueAsString(record.getAllScores() != null ? record.getAllScores() : Collections.emptyList()));
        medicalCase.setTreatment(record.getTreatment());
        medicalCase.setPrescription(record.getPrescription());
        medicalCase.setDoctorId(UserContextHolder.getUserId());
        medicalCase.setDoctorName(record.getDoctorName());
        medicalCase.setVisitTime(record.getCreateTime() != null ? record.getCreateTime() : LocalDateTime.now());
        medicalCase.setSimulation(0);
        medicalCase.setDeleted(0);
        return medicalCase;
    }

    private DiagnosisRecord fromMedicalCase(MedicalCase medicalCase) {
        DiagnosisRecord record = new DiagnosisRecord();
        record.setId(String.valueOf(medicalCase.getId()));
        record.setCaseNo(medicalCase.getCaseNo());
        record.setPatientName(medicalCase.getPatientName());
        record.setPatientIdCard(medicalCase.getPatientIdHash());
        record.setPatientPhone(medicalCase.getPatientPhone());
        record.setPatientAge(medicalCase.getPatientAge());
        record.setPatientGender(medicalCase.getPatientGender());
        record.setChiefComplaint(medicalCase.getChiefComplaint());
        record.setDoctorName(medicalCase.getDoctorName());
        record.setSymptoms(readList(medicalCase.getSymptoms(), new TypeReference<List<String>>() {}));
        record.setDiagnosisResult(medicalCase.getDiagnosisResult());
        record.setPattern(medicalCase.getDiagnosisResult());
        record.setTreatment(medicalCase.getTreatment());
        record.setPrescription(medicalCase.getPrescription());
        record.setCreateTime(medicalCase.getVisitTime() != null ? medicalCase.getVisitTime() : medicalCase.getCreateTime());
        record.setAllScores(readList(medicalCase.getAllScores(), new TypeReference<List<SyndromeScoreVO>>() {}));
        record.setDiagnosedPatterns(readList(medicalCase.getDiagnosedPatterns(), new TypeReference<List<String>>() {}));
        record.setScore(record.getAllScores() == null ? 0.0 : record.getAllScores().stream()
                .filter(Objects::nonNull)
                .mapToDouble(s -> s.getScore() == null ? 0.0 : s.getScore())
                .sum());
        return record;
    }

    private <T> T readList(String json, TypeReference<T> typeReference) {
        try {
            if (json == null || json.isEmpty()) {
                return objectMapper.readValue("[]", typeReference);
            }
            return objectMapper.readValue(json, typeReference);
        } catch (Exception e) {
            try {
                return objectMapper.readValue("[]", typeReference);
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private List<DiagnosisRecord> loadDbRecords(String doctorName) {
        try {
            LambdaQueryWrapper<MedicalCase> wrapper = new LambdaQueryWrapper<MedicalCase>()
                    .eq(MedicalCase::getSimulation, 0)
                    .orderByDesc(MedicalCase::getVisitTime);
            if (doctorName != null && !doctorName.isEmpty()) {
                wrapper.eq(MedicalCase::getDoctorName, doctorName);
            }
            return medicalCaseMapper.selectList(wrapper).stream()
                    .map(this::fromMedicalCase)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Load medical_case failed, fallback to memory: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private synchronized void ensureBaselineMedicalCases() {
        try {
            Long count = medicalCaseMapper.selectCount(new LambdaQueryWrapper<MedicalCase>().eq(MedicalCase::getSimulation, 0));
            if (count != null && count >= BASELINE_CASE_COUNT) {
                return;
            }
            Set<String> existingCaseNos = medicalCaseMapper.selectList(
                            new LambdaQueryWrapper<MedicalCase>()
                                    .eq(MedicalCase::getSimulation, 0))
                    .stream()
                    .map(MedicalCase::getCaseNo)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            int inserted = 0;
            for (SeedCase seedCase : buildSeedCases()) {
                if (existingCaseNos.contains(seedCase.caseNo)) {
                    continue;
                }
                MedicalCase medicalCase = toMedicalCase(seedCase.record, seedCase.caseNo);
                medicalCaseMapper.insert(medicalCase);
                inserted++;
            }
            if (inserted > 0) {
                log.info("Seeded {} baseline medical_case records into database", inserted);
            }
        } catch (Exception e) {
            log.warn("Seed baseline medical_case skipped: {}", e.getMessage());
        }
    }

    private List<SeedCase> buildSeedCases() {
        return Arrays.asList(
                seedCase("CASE-20260504-001", "张云泽", "530102198806121237", "13800138001", "张医生", Arrays.asList("咳嗽", "气短", "腰膝酸软"), "肺肾气虚证", 0),
                seedCase("CASE-20260503-004", "林秋", "510104197905091245", "13800138002", "王医生", Arrays.asList("咳痰", "胸闷", "食欲不振"), "脾虚痰湿证", 1),
                seedCase("CASE-20260502-003", "陈若", "520103199908161228", "13800138003", "李医生", Arrays.asList("胸胁胀痛", "情绪烦躁", "睡眠浅"), "肝郁气滞证", 2),
                seedCase("CASE-20260501-006", "赵明", "450103199201051231", "13800138004", "张医生", Arrays.asList("恶寒", "发热", "头痛"), "风寒束表证", 3),
                seedCase("CASE-20260430-002", "周婉", "440106198703181229", "13800138006", "陈医生", Arrays.asList("口渴", "痰黄", "胸闷"), "痰热壅肺证", 5),
                seedCase("CASE-20260429-005", "吴建国", "500103195901221231", "13800138005", "王医生", Arrays.asList("久咳久喘", "活动后气短", "自汗"), "肺气虚证", 6),
                seedCase("CASE-20260428-007", "许宁", "430103198901091229", "13800138007", "李医生", Arrays.asList("睡眠浅", "善太息", "胸胁胀痛"), "肝郁气滞证", 7),
                seedCase("CASE-20260427-008", "李青", "110101199602121229", "13800138008", "周医生", Arrays.asList("咽痛", "发热", "咳嗽"), "风热犯肺证", 8),
                seedCase("CASE-20260426-009", "唐敏", "530111197706151221", "13800138009", "张医生", Arrays.asList("气短", "自汗", "乏力"), "肺气虚证", 9),
                seedCase("CASE-20260425-010", "蒋禾", "510106198812021232", "13800138010", "王医生", Arrays.asList("痰多", "胸闷", "纳差"), "脾虚痰湿证", 10),
                seedCase("CASE-20260424-011", "罗欣", "520102199510201225", "13800138011", "陈医生", Arrays.asList("口渴", "痰黄黏稠", "舌红苔黄"), "痰热壅肺证", 11),
                seedCase("CASE-20260423-012", "黄岚", "450107198406071226", "13800138012", "李医生", Arrays.asList("恶寒", "头痛", "流清涕"), "风寒束表证", 12),
                seedCase("CASE-20260422-013", "梁远", "440305197911261227", "13800138013", "周医生", Arrays.asList("久咳", "夜尿增多", "腰膝酸软"), "肺肾气虚证", 13),
                seedCase("CASE-20260421-014", "邓琳", "500105199303181228", "13800138014", "王医生", Arrays.asList("胸胁胀痛", "烦躁", "脉弦"), "肝郁气滞证", 14),
                seedCase("CASE-20260420-015", "曾凯", "430111198102041229", "13800138015", "张医生", Arrays.asList("咳嗽", "痰黄", "胸闷"), "痰热壅肺证", 15),
                seedCase("CASE-20260419-016", "何舒", "110108199912221230", "13800138016", "李医生", Arrays.asList("发热", "咽痛", "口渴"), "风热犯肺证", 16),
                seedCase("CASE-20260418-017", "马成", "530103196812011231", "13800138017", "陈医生", Arrays.asList("活动后气短", "自汗", "面色少华"), "肺气虚证", 17),
                seedCase("CASE-20260417-018", "苏然", "510107199706231232", "13800138018", "周医生", Arrays.asList("便溏", "痰白", "舌胖齿痕"), "脾虚痰湿证", 18)
        );
    }

    private SeedCase seedCase(String caseNo, String name, String idCard, String phone, String doctor, List<String> symptoms, String pattern, int daysAgo) {
        return new SeedCase(caseNo, seed(name, idCard, phone, doctor, symptoms, pattern, daysAgo));
    }

    private DiagnosisRecord seed(String name, String idCard, String phone, String doctor, List<String> symptoms, String pattern, int daysAgo) {
        DiagnosisRecord record = new DiagnosisRecord();
        record.setPatientName(name);
        record.setPatientIdCard(idCard);
        record.setPatientPhone(phone);
        record.setPatientAge(28 + (daysAgo % 15) * 3);
        record.setPatientGender(daysAgo % 2 == 0 ? "男" : "女");
        record.setDoctorName(doctor);
        record.setSymptoms(symptoms);
        record.setDiagnosisResult(pattern);
        record.setPattern(pattern);
        record.setDiagnosedPatterns(Collections.singletonList(pattern));
        record.setAllScores(Collections.emptyList());
        record.setScore(86.0 - daysAgo);
        record.setChiefComplaint(buildChiefComplaint(pattern, symptoms));
        record.setTreatment(buildTreatment(pattern));
        record.setPrescription(buildPrescription(pattern));
        record.setCreateTime(LocalDateTime.now().minusDays(daysAgo).withHour(9 + (daysAgo % 8)).withMinute(12));
        return record;
    }

    private String buildChiefComplaint(String pattern, List<String> symptoms) {
        if (symptoms == null || symptoms.isEmpty()) {
            return pattern + "相关症状待补充。";
        }
        return String.join("、", symptoms.stream().limit(3).collect(Collectors.toList())) + "，考虑" + pattern + "。";
    }

    private String buildTreatment(String pattern) {
        return switch (pattern) {
            case "肺肾气虚证" -> "补肺纳肾，益气平喘";
            case "脾虚痰湿证" -> "健脾益气，燥湿化痰";
            case "肝郁气滞证" -> "疏肝解郁，理气止痛";
            case "风寒束表证" -> "辛温解表，宣肺散寒";
            case "痰热壅肺证" -> "清热化痰，肃肺止咳";
            case "肺气虚证" -> "补益肺气，止咳平喘";
            case "风热犯肺证" -> "疏风清热，宣肺利咽";
            default -> "辨证施治";
        };
    }

    private String buildPrescription(String pattern) {
        return switch (pattern) {
            case "肺肾气虚证" -> "补肺汤合金匮肾气丸加减";
            case "脾虚痰湿证" -> "六君子汤合二陈汤加减";
            case "肝郁气滞证" -> "柴胡疏肝散加减";
            case "风寒束表证" -> "荆防败毒散加减";
            case "痰热壅肺证" -> "清金化痰汤加减";
            case "肺气虚证" -> "补肺汤加减";
            case "风热犯肺证" -> "桑菊饮加减";
            default -> "结合辨证进一步加减";
        };
    }

    private static class SeedCase {
        private final String caseNo;
        private final DiagnosisRecord record;

        private SeedCase(String caseNo, DiagnosisRecord record) {
            this.caseNo = caseNo;
            this.record = record;
        }
    }
}
