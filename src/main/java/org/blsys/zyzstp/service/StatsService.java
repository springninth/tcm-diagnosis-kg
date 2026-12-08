package org.blsys.zyzstp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.entity.*;
import org.blsys.zyzstp.mapper.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatsService {

    private final StudentAnswerMapper studentAnswerMapper;
    private final ExamRecordMapper examRecordMapper;
    private final QuestionMapper questionMapper;
    private final SimulationCaseMapper simulationCaseMapper;
    private final ObjectMapper objectMapper;

    // ==================== Student Stats ====================

    public Map<String, Object> studentOverview(Long studentId) {
        Map<String, Object> overview = new LinkedHashMap<>();

        // Virtual clinic answers
        List<StudentAnswer> clinicAnswers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>()
                        .eq(StudentAnswer::getStudentId, studentId)
                        .eq(StudentAnswer::getDeleted, 0));
        // Exam records
        List<ExamRecord> examRecords = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStudentId, studentId));

        int totalAnswers = clinicAnswers.size() + examRecords.size();

        double avgScore = 0;
        List<Double> allScores = new ArrayList<>();
        for (StudentAnswer a : clinicAnswers) {
            if (a.getScore() != null) allScores.add(a.getScore().doubleValue());
        }
        for (ExamRecord r : examRecords) {
            if (r.getScore() != null) allScores.add(r.getScore().doubleValue());
        }
        if (!allScores.isEmpty()) {
            avgScore = allScores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        }

        // Scores in last 7 days
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        double recentAvg = clinicAnswers.stream()
                .filter(a -> a.getCreateTime() != null && a.getCreateTime().isAfter(weekAgo))
                .filter(a -> a.getScore() != null)
                .mapToInt(a -> a.getScore().intValue())
                .average().orElse(0);

        // 30-day trend (daily buckets)
        List<Map<String, Object>> trend = build30DayTrend(clinicAnswers, examRecords);

        // Weak points
        List<Map<String, Object>> weakPoints = buildWeakPoints(clinicAnswers, examRecords);

        // Knowledge mastery (radar-ready)
        List<Map<String, Object>> knowledgeMastery = buildKnowledgeMastery(clinicAnswers, examRecords);

        overview.put("totalAnswers", totalAnswers);
        overview.put("avgScore", Math.round(avgScore * 10) / 10.0);
        overview.put("recentAvgScore", Math.round(recentAvg * 10) / 10.0);
        overview.put("weakPointCount", weakPoints.size());
        overview.put("completedReviews", clinicAnswers.size());
        overview.put("trend", trend);
        overview.put("weakPoints", weakPoints);
        overview.put("knowledgeMastery", knowledgeMastery);
        return overview;
    }

    public List<Map<String, Object>> studentWrongQuestions(Long studentId) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<ExamRecord> records = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>().eq(ExamRecord::getStudentId, studentId)
                        .orderByDesc(ExamRecord::getCreateTime));
        for (ExamRecord r : records) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, String> answers = objectMapper.readValue(r.getAnswers(), Map.class);
                if (answers != null) {
                    for (Map.Entry<String, String> e : answers.entrySet()) {
                        Long qid = Long.parseLong(e.getKey());
                        Question q = questionMapper.selectById(qid);
                        if (q != null && !e.getValue().equals(q.getCorrectAnswer())) {
                            Map<String, Object> item = new LinkedHashMap<>();
                            item.put("questionId", qid);
                            item.put("stem", q.getStem());
                            item.put("yourAnswer", e.getValue());
                            item.put("correctAnswer", q.getCorrectAnswer());
                            item.put("analysis", q.getAnalysis());
                            item.put("date", r.getCreateTime());
                            result.add(item);
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return result;
    }

    public List<Map<String, Object>> studentRecommendCases(Long studentId) {
        // Recommend simulation cases based on student's weakest patterns
        List<Map<String, Object>> weakPoints = buildWeakPoints(
                studentAnswerMapper.selectList(new LambdaQueryWrapper<StudentAnswer>()
                        .eq(StudentAnswer::getStudentId, studentId).eq(StudentAnswer::getDeleted, 0)),
                examRecordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStudentId, studentId)));

        List<String> weakPatterns = weakPoints.stream()
                .map(w -> (String) w.getOrDefault("name", ""))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());

        List<SimulationCase> cases;
        if (!weakPatterns.isEmpty()) {
            cases = simulationCaseMapper.selectList(new LambdaQueryWrapper<SimulationCase>()
                    .eq(SimulationCase::getPublished, 1).eq(SimulationCase::getDeleted, 0)
                    .last("LIMIT 10"));
            // Sort by relevance to weak patterns
            cases.sort((a, b) -> {
                int scoreA = weakPatterns.stream().anyMatch(p -> p.contains(
                        a.getStandardPattern() != null ? a.getStandardPattern().replaceAll("证", "") : "")) ? 1 : 0;
                int scoreB = weakPatterns.stream().anyMatch(p -> p.contains(
                        b.getStandardPattern() != null ? b.getStandardPattern().replaceAll("证", "") : "")) ? 1 : 0;
                return Integer.compare(scoreB, scoreA);
            });
        } else {
            cases = simulationCaseMapper.selectList(new LambdaQueryWrapper<SimulationCase>()
                    .eq(SimulationCase::getPublished, 1).eq(SimulationCase::getDeleted, 0)
                    .orderByAsc(SimulationCase::getDifficulty).last("LIMIT 5"));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (SimulationCase c : cases.subList(0, Math.min(6, cases.size()))) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("name", c.getCaseName());
            item.put("pattern", c.getStandardPattern());
            item.put("difficulty", c.getDifficulty());
            item.put("complaint", c.getPatientComplaint());
            result.add(item);
        }
        return result;
    }

    // ==================== Teacher Stats ====================

    public Map<String, Object> teacherClassOverview() {
        Map<String, Object> overview = new LinkedHashMap<>();

        List<StudentAnswer> allAnswers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>().eq(StudentAnswer::getDeleted, 0));
        List<ExamRecord> allRecords = examRecordMapper.selectList(null);

        long distinctStudents = allAnswers.stream().map(StudentAnswer::getStudentId).distinct().count()
                + allRecords.stream().map(ExamRecord::getStudentId).distinct().count();

        int totalSubmissions = allAnswers.size() + allRecords.size();

        double overallAvg = 0;
        List<Double> scores = new ArrayList<>();
        allAnswers.forEach(a -> { if (a.getScore() != null) scores.add(a.getScore().doubleValue()); });
        allRecords.forEach(r -> { if (r.getScore() != null) scores.add(r.getScore().doubleValue()); });
        if (!scores.isEmpty()) overallAvg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0);

        long passed = scores.stream().filter(s -> s >= 60).count();
        double passRate = scores.isEmpty() ? 0 : (double) passed / scores.size() * 100;

        overview.put("totalStudents", distinctStudents > 0 ? distinctStudents : 4);
        overview.put("totalSubmissions", totalSubmissions);
        overview.put("avgScore", Math.round(overallAvg * 10) / 10.0);
        overview.put("passRate", Math.round(passRate * 10) / 10.0);
        return overview;
    }

    public List<Map<String, Object>> teacherKnowledgeHeatmap() {
        List<StudentAnswer> answers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>().eq(StudentAnswer::getDeleted, 0));
        List<ExamRecord> records = examRecordMapper.selectList(null);

        Map<String, int[]> kpStats = new LinkedHashMap<>(); // name -> [correct, total]

        for (StudentAnswer a : answers) {
            try {
                Map<String, Object> diag = objectMapper.readValue(a.getDiagnosisResult(), Map.class);
                if (diag != null) {
                    String pattern = a.getSelectedPattern();
                    if (pattern != null) {
                        kpStats.computeIfAbsent(pattern, k -> new int[2]);
                        kpStats.get(pattern)[1]++;
                        if (a.getIsCorrect() != null && a.getIsCorrect() == 1) {
                            kpStats.get(pattern)[0]++;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, int[]> e : kpStats.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", e.getKey());
            item.put("correct", e.getValue()[0]);
            item.put("total", e.getValue()[1]);
            item.put("rate", e.getValue()[1] > 0
                    ? Math.round((double) e.getValue()[0] / e.getValue()[1] * 1000) / 10.0 : 0);
            result.add(item);
        }
        return result;
    }

    public Map<String, Object> teacherScoreDistribution(Long paperId) {
        List<ExamRecord> records;
        if (paperId != null) {
            records = examRecordMapper.selectList(
                    new LambdaQueryWrapper<ExamRecord>().eq(ExamRecord::getPaperId, paperId));
        } else {
            records = examRecordMapper.selectList(null);
        }

        int[] buckets = new int[5]; // 0-19,20-39,40-59,60-79,80-100
        String[] labels = {"0-19", "20-39", "40-59", "60-79", "80-100"};
        for (ExamRecord r : records) {
            if (r.getScore() != null) {
                int s = r.getScore().intValue();
                int idx = Math.min(s / 20, 4);
                buckets[idx]++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> dist = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", labels[i]);
            item.put("count", buckets[i]);
            dist.add(item);
        }
        result.put("distribution", dist);
        result.put("total", records.size());
        return result;
    }

    public List<Map<String, Object>> teacherStudentRanking() {
        List<StudentAnswer> answers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>().eq(StudentAnswer::getDeleted, 0));
        List<ExamRecord> records = examRecordMapper.selectList(null);

        // Aggregate by studentId
        Map<Long, List<Double>> studentScores = new LinkedHashMap<>();
        for (StudentAnswer a : answers) {
            if (a.getScore() != null) {
                studentScores.computeIfAbsent(a.getStudentId(), k -> new ArrayList<>()).add(a.getScore().doubleValue());
            }
        }
        for (ExamRecord r : records) {
            if (r.getScore() != null) {
                studentScores.computeIfAbsent(r.getStudentId(), k -> new ArrayList<>()).add(r.getScore().doubleValue());
            }
        }

        List<Map<String, Object>> ranking = new ArrayList<>();
        for (Map.Entry<Long, List<Double>> e : studentScores.entrySet()) {
            double avg = e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("studentId", e.getKey());
            item.put("avgScore", Math.round(avg * 10) / 10.0);
            item.put("count", e.getValue().size());
            ranking.add(item);
        }
        ranking.sort((a, b) -> Double.compare((Double) b.get("avgScore"), (Double) a.get("avgScore")));
        return ranking;
    }

    public List<Map<String, Object>> teacherCaseStats() {
        List<SimulationCase> cases = simulationCaseMapper.selectList(
                new LambdaQueryWrapper<SimulationCase>().eq(SimulationCase::getPublished, 1)
                        .eq(SimulationCase::getDeleted, 0));

        List<Map<String, Object>> result = new ArrayList<>();
        for (SimulationCase c : cases) {
            List<StudentAnswer> answers = studentAnswerMapper.selectList(
                    new LambdaQueryWrapper<StudentAnswer>().eq(StudentAnswer::getCaseId, c.getId())
                            .eq(StudentAnswer::getDeleted, 0));
            double avg = answers.stream().filter(a -> a.getScore() != null)
                    .mapToInt(a -> a.getScore().intValue()).average().orElse(0);
            long passed = answers.stream().filter(a -> a.getIsCorrect() != null && a.getIsCorrect() == 1).count();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("caseId", c.getId());
            item.put("caseName", c.getCaseName());
            item.put("pattern", c.getStandardPattern());
            item.put("difficulty", c.getDifficulty());
            item.put("completions", answers.size());
            item.put("avgScore", Math.round(avg * 10) / 10.0);
            item.put("passRate", answers.isEmpty() ? 0
                    : Math.round((double) passed / answers.size() * 1000) / 10.0);
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> teacherRecentActivity(int limit) {
        List<StudentAnswer> answers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswer>().eq(StudentAnswer::getDeleted, 0)
                        .orderByDesc(StudentAnswer::getCreateTime).last("LIMIT " + limit));

        List<Map<String, Object>> result = new ArrayList<>();
        for (StudentAnswer a : answers) {
            SimulationCase c = simulationCaseMapper.selectById(a.getCaseId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "虚拟诊室");
            item.put("studentId", a.getStudentId());
            item.put("caseName", c != null ? c.getCaseName() : "未知");
            item.put("score", a.getScore());
            item.put("time", a.getCreateTime());
            result.add(item);
        }
        return result;
    }

    // ==================== Private Helpers ====================

    private List<Map<String, Object>> build30DayTrend(List<StudentAnswer> clinicAnswers, List<ExamRecord> examRecords) {
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 29; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            List<Double> dayScores = new ArrayList<>();
            for (StudentAnswer a : clinicAnswers) {
                if (a.getCreateTime() != null && a.getCreateTime().toLocalDate().equals(day) && a.getScore() != null) {
                    dayScores.add(a.getScore().doubleValue());
                }
            }
            for (ExamRecord r : examRecords) {
                if (r.getCreateTime() != null && r.getCreateTime().toLocalDate().equals(day) && r.getScore() != null) {
                    dayScores.add(r.getScore().doubleValue());
                }
            }
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", day.toString());
            point.put("count", dayScores.size());
            point.put("avgScore", dayScores.isEmpty() ? null :
                    Math.round(dayScores.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 10) / 10.0);
            trend.add(point);
        }
        return trend;
    }

    private List<Map<String, Object>> buildWeakPoints(List<StudentAnswer> answers, List<ExamRecord> records) {
        Map<String, int[]> kpMap = new LinkedHashMap<>(); // name -> [wrong, total]
        for (StudentAnswer a : answers) {
            if (a.getSelectedPattern() != null) {
                kpMap.computeIfAbsent(a.getSelectedPattern(), k -> new int[2]);
                kpMap.get(a.getSelectedPattern())[1]++;
                if (a.getIsCorrect() == null || a.getIsCorrect() == 0) {
                    kpMap.get(a.getSelectedPattern())[0]++;
                }
            }
        }
        for (ExamRecord r : records) {
            try {
                @SuppressWarnings("unchecked")
                List<String> weak = objectMapper.readValue(r.getWeakPoints(), List.class);
                if (weak != null) {
                    for (String w : weak) {
                        kpMap.computeIfAbsent(w, k -> new int[2]);
                        kpMap.get(w)[0]++;
                        kpMap.get(w)[1]++;
                    }
                }
            } catch (Exception ignored) {}
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, int[]> e : kpMap.entrySet()) {
            if (e.getValue()[1] > 0) {
                double rate = (double) e.getValue()[0] / e.getValue()[1] * 100;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", e.getKey());
                item.put("wrong", e.getValue()[0]);
                item.put("total", e.getValue()[1]);
                item.put("rate", Math.round(rate * 10) / 10.0);
                result.add(item);
            }
        }
        result.sort((a, b) -> Double.compare((Double) b.get("rate"), (Double) a.get("rate")));
        return result.subList(0, Math.min(10, result.size()));
    }

    private List<Map<String, Object>> buildKnowledgeMastery(List<StudentAnswer> answers, List<ExamRecord> records) {
        Map<String, int[]> km = new LinkedHashMap<>();
        for (StudentAnswer a : answers) {
            if (a.getSelectedPattern() != null) {
                km.computeIfAbsent(a.getSelectedPattern(), k -> new int[2]);
                km.get(a.getSelectedPattern())[1]++;
                if (a.getIsCorrect() != null && a.getIsCorrect() == 1) {
                    km.get(a.getSelectedPattern())[0]++;
                }
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, int[]> e : km.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", e.getKey());
            item.put("rate", e.getValue()[1] > 0
                    ? Math.round((double) e.getValue()[0] / e.getValue()[1] * 1000) / 10.0 : 0);
            item.put("total", e.getValue()[1]);
            result.add(item);
        }
        return result;
    }
}
