package org.blsys.zyzstp.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.ai.AiPatientService;
import org.blsys.zyzstp.ai.DeepSeekClient;
import org.blsys.zyzstp.entity.Question;
import org.blsys.zyzstp.entity.SimulationCase;
import org.blsys.zyzstp.entity.StudentAnswer;
import org.blsys.zyzstp.mapper.QuestionMapper;
import org.blsys.zyzstp.mapper.SimulationCaseMapper;
import org.blsys.zyzstp.mapper.StudentAnswerMapper;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.security.UserContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/virtual-clinic")
@RequiredArgsConstructor
public class VirtualClinicController {

    private final AiPatientService aiPatientService;
    private final SimulationCaseMapper simulationCaseMapper;
    private final StudentAnswerMapper studentAnswerMapper;
    private final QuestionMapper questionMapper;
    private final ObjectMapper objectMapper;

    @PostMapping("/chat")
    public ApiResponse<Map<String, Object>> chat(@RequestBody Map<String, Object> request) {
        try {
            Long caseId = toLong(request.get("caseId"));
            String message = (String) request.get("message");
            @SuppressWarnings("unchecked")
            List<Map<String, String>> rawHistory = (List<Map<String, String>>) request.getOrDefault("history", Collections.emptyList());

            if (caseId == null || message == null || message.isBlank()) {
                return ApiResponse.error("caseId and message are required");
            }

            SimulationCase simCase = simulationCaseMapper.selectById(caseId);
            if (simCase == null || Integer.valueOf(1).equals(simCase.getDeleted())) {
                return ApiResponse.error("病例不存在");
            }

            List<DeepSeekClient.ChatMessage> history = new ArrayList<>();
            if (rawHistory != null) {
                for (Map<String, String> h : rawHistory) {
                    history.add(new DeepSeekClient.ChatMessage(
                            h.getOrDefault("role", "user"),
                            h.getOrDefault("content", "")));
                }
            }

            String reply = aiPatientService.chat(simCase, history, message);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("reply", reply);
            result.put("caseId", caseId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("Virtual clinic chat failed", e);
            return ApiResponse.error("问诊失败: " + e.getMessage());
        }
    }

    @PostMapping("/submit")
    public ApiResponse<Map<String, Object>> submitDiagnosis(@RequestBody Map<String, Object> request) {
        try {
            Long studentId = UserContextHolder.getUserId();
            Long caseId = toLong(request.get("caseId"));
            if (studentId == null || caseId == null) {
                return ApiResponse.error("需登录后提交");
            }

            SimulationCase simCase = simulationCaseMapper.selectById(caseId);
            if (simCase == null) {
                return ApiResponse.error("病例不存在");
            }

            @SuppressWarnings("unchecked")
            List<String> selectedSymptoms = (List<String>) request.getOrDefault("selectedSymptoms", Collections.emptyList());
            String selectedPattern = (String) request.get("selectedPattern");
            String treatment = (String) request.get("treatment");
            String prescription = (String) request.get("prescription");
            Integer spendTime = request.get("spendTime") != null ? toInt(request.get("spendTime")) : 0;

            // Score calculation
            int score = 0;
            StringBuilder feedback = new StringBuilder();

            // Pattern match (45 points)
            String standardPattern = simCase.getStandardPattern();
            if (standardPattern != null && standardPattern.equals(selectedPattern)) {
                score += 45;
                feedback.append("证型判断正确；");
            } else if (standardPattern != null && selectedPattern != null
                    && standardPattern.replaceAll("证|之|兼", "").contains(selectedPattern.replaceAll("证|之|兼", ""))) {
                score += 30;
                feedback.append("证型部分正确，标准为").append(standardPattern).append("；");
            } else {
                score += 10;
                feedback.append("证型需再斟酌，标准为").append(standardPattern != null ? standardPattern : "未知").append("；");
            }

            // Symptom coverage (30 points)
            int symptomScore = 0;
            try {
                List<String> standardSx = objectMapper.readValue(simCase.getStandardSymptoms(),
                        objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
                long matchCount = selectedSymptoms.stream()
                        .filter(s -> standardSx.stream().anyMatch(std -> std.contains(s) || s.contains(std)))
                        .count();
                if (!standardSx.isEmpty()) {
                    symptomScore = (int) Math.round(30.0 * matchCount / standardSx.size());
                }
                score += symptomScore;
                feedback.append("症状命中").append(matchCount).append("/").append(standardSx.size()).append("；");
            } catch (Exception e) {
                score += 15;
                feedback.append("症状评分取默认值；");
            }

            // Treatment (15 points)
            if (treatment != null && !treatment.isBlank()) {
                score += 12;
                feedback.append("治法已记录；");
            }

            // Prescription (10 points)
            if (prescription != null && !prescription.isBlank()) {
                score += 8;
                feedback.append("方药已记录。");
            }

            // Choice questions scoring (bonus up to 10 points)
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choiceAnswers = (List<Map<String, Object>>) request.getOrDefault("choiceAnswers", Collections.emptyList());
            int choiceCorrect = 0;
            if (choiceAnswers != null && !choiceAnswers.isEmpty()) {
                for (Map<String, Object> ca : choiceAnswers) {
                    Long qid = toLong(ca.get("questionId"));
                    String ans = (String) ca.get("answer");
                    if (qid != null && ans != null) {
                        Question q = questionMapper.selectById(qid);
                        if (q != null && ans.equals(q.getCorrectAnswer())) {
                            choiceCorrect++;
                        }
                    }
                }
                if (!choiceAnswers.isEmpty()) {
                    int choiceBonus = (int) Math.round(10.0 * choiceCorrect / choiceAnswers.size());
                    score += choiceBonus;
                    feedback.append("选择题").append(choiceCorrect).append("/").append(choiceAnswers.size()).append("正确；");
                }
            }

            Map<String, Object> diagnosisResult = new LinkedHashMap<>();
            diagnosisResult.put("selectedSymptoms", selectedSymptoms);
            diagnosisResult.put("selectedPattern", selectedPattern);
            diagnosisResult.put("treatment", treatment);
            diagnosisResult.put("prescription", prescription);
            diagnosisResult.put("symptomScore", symptomScore);

            StudentAnswer answer = new StudentAnswer();
            answer.setStudentId(studentId);
            answer.setCaseId(caseId);
            answer.setSelectedSymptoms(objectMapper.writeValueAsString(selectedSymptoms));
            answer.setSelectedPattern(selectedPattern);
            answer.setScore(BigDecimal.valueOf(score));
            answer.setIsCorrect(score >= 60 ? 1 : 0);
            answer.setFeedback(feedback.toString());
            answer.setDiagnosisResult(objectMapper.writeValueAsString(diagnosisResult));
            answer.setSpendTime(spendTime);
            answer.setDeleted(0);
            answer.setCreateTime(LocalDateTime.now());
            answer.setUpdateTime(LocalDateTime.now());
            studentAnswerMapper.insert(answer);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("score", score);
            result.put("feedback", feedback.toString());
            result.put("standardPattern", standardPattern);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("Submit diagnosis failed", e);
            return ApiResponse.error("提交失败: " + e.getMessage());
        }
    }

    @GetMapping("/my-answers")
    public ApiResponse<List<Map<String, Object>>> myAnswers() {
        try {
            Long studentId = UserContextHolder.getUserId();
            if (studentId == null) {
                return ApiResponse.error("需登录");
            }
            List<StudentAnswer> list = studentAnswerMapper.selectList(
                    new LambdaQueryWrapper<StudentAnswer>()
                            .eq(StudentAnswer::getStudentId, studentId)
                            .eq(StudentAnswer::getDeleted, 0)
                            .orderByDesc(StudentAnswer::getCreateTime));

            List<Map<String, Object>> result = new ArrayList<>();
            for (StudentAnswer a : list) {
                SimulationCase simCase = simulationCaseMapper.selectById(a.getCaseId());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", a.getId());
                item.put("caseId", a.getCaseId());
                item.put("caseName", simCase != null ? simCase.getCaseName() : "未知病例");
                item.put("score", a.getScore());
                item.put("feedback", a.getFeedback());
                item.put("isCorrect", a.getIsCorrect());
                item.put("createTime", a.getCreateTime());
                result.add(item);
            }
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("Get my answers failed", e);
            return ApiResponse.error("获取失败: " + e.getMessage());
        }
    }

    @GetMapping("/questions/{caseId}")
    public ApiResponse<List<Map<String, Object>>> getQuestionsForCase(@PathVariable Long caseId) {
        try {
            SimulationCase simCase = simulationCaseMapper.selectById(caseId);
            if (simCase == null) {
                return ApiResponse.success(Collections.emptyList());
            }
            String syndrome = simCase.getStandardPattern();
            List<Question> questions;
            if (syndrome != null && !syndrome.isBlank()) {
                // Try syndrome match first
                questions = questionMapper.selectList(
                        new LambdaQueryWrapper<Question>()
                                .eq(Question::getDeleted, 0)
                                .eq(Question::getSyndrome, syndrome)
                                .orderByAsc(Question::getDifficulty)
                                .last("LIMIT 20"));
                // Fallback: any questions if nothing matches
                if (questions.isEmpty()) {
                    questions = questionMapper.selectList(
                            new LambdaQueryWrapper<Question>()
                                    .eq(Question::getDeleted, 0)
                                    .orderByAsc(Question::getDifficulty)
                                    .last("LIMIT 20"));
                }
            } else {
                questions = questionMapper.selectList(
                        new LambdaQueryWrapper<Question>()
                                .eq(Question::getDeleted, 0)
                                .orderByAsc(Question::getDifficulty)
                                .last("LIMIT 20"));
            }
            List<Map<String, Object>> result = new ArrayList<>();
            for (Question q : questions) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", q.getId());
                item.put("questionType", q.getQuestionType());
                item.put("stem", q.getStem());
                item.put("options", q.getOptions());
                item.put("difficulty", q.getDifficulty());
                result.add(item);
            }
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error("获取失败: " + e.getMessage());
        }
    }

    private Long toLong(Object value) {
        if (value instanceof Number n) return n.longValue();
        if (value instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    private int toInt(Object value) {
        if (value instanceof Number n) return n.intValue();
        if (value instanceof String s) {
            try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
        }
        return 0;
    }
}
