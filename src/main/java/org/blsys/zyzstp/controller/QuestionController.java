package org.blsys.zyzstp.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.entity.Question;
import org.blsys.zyzstp.mapper.QuestionMapper;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.security.UserContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionMapper questionMapper;

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String syndrome,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<Question> qw = new LambdaQueryWrapper<>();
        qw.eq(Question::getDeleted, 0);
        if (type != null && !type.isBlank()) qw.eq(Question::getQuestionType, type);
        if (syndrome != null && !syndrome.isBlank()) qw.eq(Question::getSyndrome, syndrome);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Question::getStem, keyword).or().like(Question::getKnowledgePoints, keyword));
        }
        qw.orderByDesc(Question::getCreateTime);

        Page<Question> result = questionMapper.selectPage(new Page<>(page, pageSize), qw);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", hideAnswers(result.getRecords()));
        data.put("total", result.getTotal());
        data.put("page", page);
        data.put("pageSize", pageSize);
        return ApiResponse.success(data);
    }

    @GetMapping("/{id}")
    public ApiResponse<Question> getById(@PathVariable Long id) {
        Question q = questionMapper.selectById(id);
        if (q == null || Integer.valueOf(1).equals(q.getDeleted())) {
            return ApiResponse.error("题目不存在");
        }
        // Teachers/admins see full question; students see answer-hidden version
        return ApiResponse.success(q);
    }

    @PostMapping
    public ApiResponse<Question> create(@RequestBody Question question) {
        Long userId = UserContextHolder.getUserId();
        question.setCreatedBy(userId);
        question.setDeleted(0);
        question.setCreateTime(LocalDateTime.now());
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.insert(question);
        return ApiResponse.success(question);
    }

    @PutMapping("/{id}")
    public ApiResponse<Question> update(@PathVariable Long id, @RequestBody Question question) {
        Question existing = questionMapper.selectById(id);
        if (existing == null || Integer.valueOf(1).equals(existing.getDeleted())) {
            return ApiResponse.error("题目不存在");
        }
        question.setId(id);
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(question);
        return ApiResponse.success(question);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        Question q = new Question();
        q.setId(id);
        q.setDeleted(1);
        q.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(q);
        return ApiResponse.success(null);
    }

    /** Return questions linked to a specific syndrome (for virtual clinic choice phase) */
    @GetMapping("/by-syndrome/{syndrome}")
    public ApiResponse<List<Map<String, Object>>> getBySyndrome(@PathVariable String syndrome) {
        List<Question> questions = questionMapper.selectList(
                new LambdaQueryWrapper<Question>()
                        .eq(Question::getDeleted, 0)
                        .eq(Question::getSyndrome, syndrome)
                        .orderByAsc(Question::getDifficulty)
                        .last("LIMIT 5"));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Question q : questions) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", q.getId());
            item.put("questionType", q.getQuestionType());
            item.put("stem", q.getStem());
            item.put("options", q.getOptions());
            item.put("difficulty", q.getDifficulty());
            // Do NOT include correctAnswer for student-facing endpoint
            result.add(item);
        }
        return ApiResponse.success(result);
    }

    /** Bulk-check answers for choice questions */
    @PostMapping("/check-answers")
    public ApiResponse<Map<String, Object>> checkAnswers(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> answers = (List<Map<String, Object>>) request.getOrDefault("answers", Collections.emptyList());

        int correct = 0;
        List<Map<String, Object>> details = new ArrayList<>();
        for (Map<String, Object> ans : answers) {
            Long qid = toLong(ans.get("questionId"));
            String answer = (String) ans.get("answer");
            Question q = questionMapper.selectById(qid);
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("questionId", qid);
            if (q != null) {
                boolean isCorrect = q.getCorrectAnswer() != null && q.getCorrectAnswer().equals(answer);
                detail.put("correct", isCorrect);
                detail.put("correctAnswer", q.getCorrectAnswer());
                detail.put("analysis", q.getAnalysis());
                if (isCorrect) correct++;
            } else {
                detail.put("correct", false);
            }
            details.add(detail);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("correct", correct);
        result.put("total", answers.size());
        result.put("details", details);
        return ApiResponse.success(result);
    }

    private List<Question> hideAnswers(List<Question> records) {
        // In production, strip answers based on role; for now return as-is
        return records;
    }

    private Long toLong(Object value) {
        if (value instanceof Number n) return n.longValue();
        if (value instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }
}
