package org.blsys.zyzstp.controller;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.security.UserContextHolder;
import org.blsys.zyzstp.service.StatsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    // ==================== Student ====================

    @GetMapping("/student/me/overview")
    public ApiResponse<Map<String, Object>> myOverview() {
        Long studentId = UserContextHolder.getUserId();
        if (studentId == null) return ApiResponse.error(401, "需登录");
        return ApiResponse.success(statsService.studentOverview(studentId));
    }

    @GetMapping("/student/me/weak-points")
    public ApiResponse<List<Map<String, Object>>> myWeakPoints() {
        Long studentId = UserContextHolder.getUserId();
        return ApiResponse.success(statsService.studentOverview(studentId).get("weakPoints") instanceof List
                ? (List<Map<String, Object>>) statsService.studentOverview(studentId).get("weakPoints")
                : List.of());
    }

    @GetMapping("/student/me/wrong-questions")
    public ApiResponse<List<Map<String, Object>>> myWrongQuestions() {
        Long studentId = UserContextHolder.getUserId();
        return ApiResponse.success(statsService.studentWrongQuestions(studentId));
    }

    @GetMapping("/student/me/recommend-cases")
    public ApiResponse<List<Map<String, Object>>> myRecommendCases() {
        Long studentId = UserContextHolder.getUserId();
        return ApiResponse.success(statsService.studentRecommendCases(studentId));
    }

    // ==================== Teacher ====================

    @GetMapping("/teacher/class-overview")
    public ApiResponse<Map<String, Object>> classOverview() {
        return ApiResponse.success(statsService.teacherClassOverview());
    }

    @GetMapping("/teacher/knowledge-heatmap")
    public ApiResponse<List<Map<String, Object>>> knowledgeHeatmap() {
        return ApiResponse.success(statsService.teacherKnowledgeHeatmap());
    }

    @GetMapping("/teacher/score-distribution")
    public ApiResponse<Map<String, Object>> scoreDistribution(@RequestParam(required = false) Long paperId) {
        return ApiResponse.success(statsService.teacherScoreDistribution(paperId));
    }

    @GetMapping("/teacher/student-ranking")
    public ApiResponse<List<Map<String, Object>>> studentRanking() {
        return ApiResponse.success(statsService.teacherStudentRanking());
    }

    @GetMapping("/teacher/case-stats")
    public ApiResponse<List<Map<String, Object>>> caseStats() {
        return ApiResponse.success(statsService.teacherCaseStats());
    }

    @GetMapping("/teacher/recent-activity")
    public ApiResponse<List<Map<String, Object>>> recentActivity(@RequestParam(defaultValue = "15") int limit) {
        return ApiResponse.success(statsService.teacherRecentActivity(limit));
    }
}
