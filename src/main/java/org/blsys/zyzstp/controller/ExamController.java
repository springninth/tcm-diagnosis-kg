package org.blsys.zyzstp.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.entity.ExamPaper;
import org.blsys.zyzstp.mapper.ExamPaperMapper;
import org.blsys.zyzstp.mapper.ExamPaperQuestionMapper;
import org.blsys.zyzstp.mapper.QuestionMapper;
import org.blsys.zyzstp.mapper.SimulationCaseMapper;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.security.UserContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamPaperMapper examPaperMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final SimulationCaseMapper simulationCaseMapper;

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        List<ExamPaper> papers = examPaperMapper.selectList(
                new LambdaQueryWrapper<ExamPaper>().eq(ExamPaper::getDeleted, 0)
                        .orderByDesc(ExamPaper::getCreateTime));
        List<Map<String, Object>> result = new ArrayList<>();
        for (ExamPaper p : papers) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getPaperName());
            item.put("course", p.getCourse());
            item.put("totalScore", p.getTotalScore());
            item.put("durationMin", p.getDurationMin());
            item.put("status", p.getStatus());
            item.put("createTime", p.getCreateTime());
            result.add(item);
        }
        return ApiResponse.success(result);
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long userId = UserContextHolder.getUserId();
        String name = (String) body.getOrDefault("name", "未命名考试");
        String course = (String) body.getOrDefault("course", "");
        @SuppressWarnings("unchecked")
        List<Integer> questionIds = (List<Integer>) body.getOrDefault("questionIds", Collections.emptyList());
        @SuppressWarnings("unchecked")
        List<Integer> caseIds = (List<Integer>) body.getOrDefault("caseIds", Collections.emptyList());

        ExamPaper paper = new ExamPaper();
        paper.setPaperName(name);
        paper.setCourse(course);
        paper.setTargetRole("STUDENT");
        paper.setTotalScore(java.math.BigDecimal.valueOf(100));
        paper.setDurationMin(60);
        paper.setStatus("published");
        paper.setCreatedBy(userId);
        paper.setDeleted(0);
        paper.setCreateTime(LocalDateTime.now());
        paper.setUpdateTime(LocalDateTime.now());
        examPaperMapper.insert(paper);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", paper.getId());
        result.put("name", paper.getPaperName());
        result.put("questionCount", questionIds.size());
        result.put("caseCount", caseIds.size());
        return ApiResponse.success(result);
    }
}
