package org.blsys.zyzstp.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.converter.SyndromeConverter;
import org.blsys.zyzstp.dto.DiagnosisQueryDTO;
import org.blsys.zyzstp.dto.PatientDiagnosisDTO;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.model.DiagnosisRecord;
import org.blsys.zyzstp.service.DataStorageService;
import org.blsys.zyzstp.service.KnowledgeGraphEngineService;
import org.blsys.zyzstp.vo.DiagnosisResultVO;
import org.blsys.zyzstp.vo.SymptomVO;
import org.blsys.zyzstp.vo.SyndromeVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/diagnosis")
@RequiredArgsConstructor
public class DiagnosisController {

    private final KnowledgeGraphEngineService knowledgeGraphEngine;
    private final DataStorageService dataStorageService;

    @PostMapping("/analyze")
    public ApiResponse<DiagnosisResultVO> diagnose(@Valid @RequestBody DiagnosisQueryDTO queryDTO) {
        try {
            DiagnosisResultVO result = knowledgeGraphEngine.diagnose(queryDTO.getSymptoms());
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 接诊诊断：包含患者信息，诊断完成后自动保存记录
     */
    @PostMapping("/consultation")
    public ApiResponse<DiagnosisRecord> diagnosePatient(@Valid @RequestBody PatientDiagnosisDTO requestDTO) {
        try {
            // 1. 执行辨证诊断
            DiagnosisResultVO result = knowledgeGraphEngine.diagnose(requestDTO.getSymptoms());

            // 2. 构建接诊记录
            DiagnosisRecord record = new DiagnosisRecord();
            record.setPatientName(requestDTO.getPatientName());
            record.setPatientIdCard(requestDTO.getPatientIdCard());
            record.setPatientPhone(requestDTO.getPatientPhone());
            record.setSymptoms(requestDTO.getSymptoms());

            // 提取主要证型（得分最高的）
            if (result.getDiagnosedPatterns() != null && !result.getDiagnosedPatterns().isEmpty()) {
                record.setDiagnosisResult(result.getDiagnosedPatterns().get(0));
                record.setPattern(result.getDiagnosedPatterns().get(0));
            } else {
                record.setDiagnosisResult("未明确证型");
                record.setPattern("未分类");
            }

            // 计算严重度得分（所有证素得分之和）
            double totalScore = result.getAllScores().stream()
                    .mapToDouble(s -> s.getScore())
                    .sum();
            record.setScore(totalScore);
            record.setAllScores(result.getAllScores());
            record.setDiagnosedPatterns(result.getDiagnosedPatterns());

            // 3. 保存到内存数据库
            DiagnosisRecord saved = dataStorageService.saveDiagnosisRecord(record);

            return ApiResponse.success(saved);
        } catch (Exception e) {
            return ApiResponse.error("接诊诊断失败: " + e.getMessage());
        }
    }

    @GetMapping("/symptoms")
    public ApiResponse<List<SymptomVO>> getAllSymptoms() {
        try {
            List<SymptomVO> symptoms = knowledgeGraphEngine.getAllSymptoms();
            return ApiResponse.success(symptoms);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 获取所有症状名称列表（兼容旧接口）
     */
    @GetMapping("/symptom-names")
    public ApiResponse<List<String>> getAllSymptomNames() {
        try {
            List<String> symptomNames = knowledgeGraphEngine.getAllSymptoms()
                    .stream()
                    .map(SymptomVO::getSymptomName)
                    .collect(Collectors.toList());
            return ApiResponse.success(symptomNames);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @GetMapping("/syndromes")
    public ApiResponse<List<SyndromeVO>> getAllSyndromes() {
        try {
            List<SyndromeVO> syndromes = knowledgeGraphEngine.getAllSyndromes();
            return ApiResponse.success(syndromes);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 获取所有证型名称列表（兼容旧接口）
     */
    @GetMapping("/syndrome-names")
    public ApiResponse<List<String>> getAllSyndromeNames() {
        try {
            List<String> syndromeNames = knowledgeGraphEngine.getAllSyndromes()
                    .stream()
                    .map(SyndromeVO::getSyndromeName)
                    .collect(Collectors.toList());
            return ApiResponse.success(syndromeNames);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 获取最近的接诊记录
     */
    @GetMapping("/records")
    public ApiResponse<List<DiagnosisRecord>> getRecentRecords(@RequestParam(defaultValue = "20") int limit) {
        try {
            List<DiagnosisRecord> records = dataStorageService.getRecentRecords(limit);
            return ApiResponse.success(records);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

}
