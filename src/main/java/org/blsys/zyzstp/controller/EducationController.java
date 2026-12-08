package org.blsys.zyzstp.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.entity.MedicalCase;
import org.blsys.zyzstp.entity.SimulationCase;
import org.blsys.zyzstp.mapper.MedicalCaseMapper;
import org.blsys.zyzstp.mapper.SimulationCaseMapper;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.model.DiagnosisRecord;
import org.blsys.zyzstp.security.UserContextHolder;
import org.blsys.zyzstp.service.DataStorageService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/education")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EducationController {

    private final DataStorageService dataStorageService;
    private final MedicalCaseMapper medicalCaseMapper;
    private final SimulationCaseMapper simulationCaseMapper;
    private final ObjectMapper objectMapper;

    @GetMapping("/clinical-cases")
    public ApiResponse<List<ClinicalCaseVO>> getClinicalCases() {
        try {
            List<ClinicalCaseVO> cases = dataStorageService.getAllRecords().stream()
                    .map(this::toClinicalCaseVO)
                    .collect(Collectors.toList());
            return ApiResponse.success(cases);
        } catch (Exception e) {
            return ApiResponse.error("获取历史医案失败: " + e.getMessage());
        }
    }

    @GetMapping("/simulation-cases")
    public ApiResponse<List<SimulationCaseVO>> getSimulationCases() {
        try {
            List<SimulationCaseVO> cases = simulationCaseMapper.selectList(
                            new LambdaQueryWrapper<SimulationCase>()
                                    .eq(SimulationCase::getPublished, 1)
                                    .eq(SimulationCase::getDeleted, 0)
                                    .orderByDesc(SimulationCase::getCreateTime))
                    .stream()
                    .map(this::toSimulationCaseVO)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            return ApiResponse.success(cases);
        } catch (Exception e) {
            return ApiResponse.error("获取训练病例失败: " + e.getMessage());
        }
    }

    @PostMapping("/simulation-cases")
    public ApiResponse<SimulationCaseVO> publishSimulationCase(@RequestBody PublishSimulationCaseRequest request) {
        try {
            if (request.getSourceCaseId() == null) {
                return ApiResponse.error("来源医案不能为空");
            }

            MedicalCase source = medicalCaseMapper.selectById(request.getSourceCaseId());
            if (source == null || Integer.valueOf(1).equals(source.getDeleted())) {
                return ApiResponse.error("来源医案不存在");
            }

            SimulationCase entity = new SimulationCase();
            entity.setCaseCode("SIM-" + System.currentTimeMillis());
            entity.setCaseName(request.getName());
            entity.setStandardPattern(defaultText(request.getStandardPattern(), source.getDiagnosisResult()));
            entity.setStandardSymptoms(objectMapper.writeValueAsString(readSymptoms(source.getSymptoms())));
            entity.setPatientComplaint(defaultText(request.getPatientComplaint(), source.getChiefComplaint()));
            entity.setDifficulty(toDifficultyLevel(request.getDifficulty()));
            entity.setCategory("中医四诊训练");
            entity.setTags(String.join(",", readSymptoms(source.getSymptoms())));
            entity.setSourceCaseId(source.getId());
            entity.setPublished(1);
            entity.setCreatedBy(UserContextHolder.getUserId());
            entity.setDeleted(0);
            entity.setCreateTime(LocalDateTime.now());
            entity.setUpdateTime(LocalDateTime.now());
            simulationCaseMapper.insert(entity);

            SimulationCaseVO vo = toSimulationCaseVO(entity);
            return ApiResponse.success(vo);
        } catch (Exception e) {
            return ApiResponse.error("发布训练病例失败: " + e.getMessage());
        }
    }

    private ClinicalCaseVO toClinicalCaseVO(DiagnosisRecord record) {
        ClinicalCaseVO vo = new ClinicalCaseVO();
        vo.setId(parseLong(record.getId()));
        vo.setCaseNo(record.getCaseNo());
        vo.setPatientName(record.getPatientName());
        vo.setAge(record.getPatientAge() == null ? 0 : record.getPatientAge());
        vo.setGender(defaultText(record.getPatientGender(), "未填写"));
        vo.setDoctorName(record.getDoctorName());
        vo.setVisitDate(record.getCreateTime() == null ? "" : record.getCreateTime().toLocalDate().toString());
        vo.setChiefComplaint(defaultText(record.getChiefComplaint(), String.join("、", safeList(record.getSymptoms()))));
        vo.setSymptoms(safeList(record.getSymptoms()));
        vo.setTonguePulse("由教师补充舌脉信息");
        vo.setDiagnosis(defaultText(record.getPattern(), record.getDiagnosisResult()));
        vo.setTreatment(defaultText(record.getTreatment(), "辨证施治"));
        vo.setPrescription(defaultText(record.getPrescription(), "结合辨证进一步加减"));
        vo.setSourceLabel("历史医案实时同步");
        return vo;
    }

    private SimulationCaseVO toSimulationCaseVO(SimulationCase simulationCase) {
        MedicalCase source = medicalCaseMapper.selectById(simulationCase.getSourceCaseId());
        if (source == null) {
            return null;
        }

        List<String> symptoms = readSymptoms(source.getSymptoms());
        SimulationCaseVO vo = new SimulationCaseVO();
        vo.setId(simulationCase.getId());
        vo.setName(simulationCase.getCaseName());
        vo.setPatientName(defaultText(source.getPatientName(), "匿名患者"));
        vo.setAge(source.getPatientAge() == null ? 0 : source.getPatientAge());
        vo.setGender(defaultText(source.getPatientGender(), "未填写"));
        vo.setDescription("由历史医案 " + source.getCaseNo() + " 发布为训练病例");
        vo.setChiefComplaint(defaultText(simulationCase.getPatientComplaint(), source.getChiefComplaint()));
        vo.setDifficulty(toDifficultyCode(simulationCase.getDifficulty()));
        vo.setSourceCaseNo(source.getCaseNo());
        vo.setExamPaper("自主训练病例");
        vo.setVitals(List.of(
                new LabelValueVO("接诊医师", defaultText(source.getDoctorName(), "未填写")),
                new LabelValueVO("就诊时间", source.getVisitTime() == null ? "" : source.getVisitTime().toLocalDate().toString()),
                new LabelValueVO("病例来源", "历史医案同步")
        ));
        vo.setFindings(List.of(
                new LabelValueVO("主诉", defaultText(simulationCase.getPatientComplaint(), source.getChiefComplaint())),
                new LabelValueVO("症状", String.join("、", symptoms)),
                new LabelValueVO("诊断参考", defaultText(source.getDiagnosisResult(), "未填写"))
        ));
        vo.setAnswer(new AnswerVO(
                defaultText(simulationCase.getStandardPattern(), source.getDiagnosisResult()),
                symptoms,
                defaultText(source.getTreatment(), "辨证施治"),
                defaultText(source.getPrescription(), "结合辨证进一步加减")
        ));
        return vo;
    }

    private List<String> readSymptoms(String json) {
        try {
            if (json == null || json.isEmpty()) {
                return Collections.emptyList();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<String> safeList(List<String> source) {
        return source == null ? Collections.emptyList() : source;
    }

    private String defaultText(String preferred, String fallback) {
        return preferred != null && !preferred.isBlank() ? preferred : fallback;
    }

    private Long parseLong(String value) {
        try {
            return value == null ? null : Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }

    private Integer toDifficultyLevel(String difficulty) {
        return switch (difficulty == null ? "medium" : difficulty) {
            case "easy" -> 1;
            case "hard" -> 3;
            default -> 2;
        };
    }

    private String toDifficultyCode(Integer level) {
        if (level == null) return "medium";
        return switch (level) {
            case 1 -> "easy";
            case 3 -> "hard";
            default -> "medium";
        };
    }

    public static class PublishSimulationCaseRequest {
        private Long sourceCaseId;
        private String name;
        private String difficulty;
        private String standardPattern;
        private String patientComplaint;

        public Long getSourceCaseId() {
            return sourceCaseId;
        }

        public void setSourceCaseId(Long sourceCaseId) {
            this.sourceCaseId = sourceCaseId;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDifficulty() {
            return difficulty;
        }

        public void setDifficulty(String difficulty) {
            this.difficulty = difficulty;
        }

        public String getStandardPattern() {
            return standardPattern;
        }

        public void setStandardPattern(String standardPattern) {
            this.standardPattern = standardPattern;
        }

        public String getPatientComplaint() {
            return patientComplaint;
        }

        public void setPatientComplaint(String patientComplaint) {
            this.patientComplaint = patientComplaint;
        }
    }

    public static class ClinicalCaseVO {
        private Long id;
        private String caseNo;
        private String patientName;
        private int age;
        private String gender;
        private String doctorName;
        private String visitDate;
        private String chiefComplaint;
        private List<String> symptoms;
        private String tonguePulse;
        private String diagnosis;
        private String treatment;
        private String prescription;
        private String sourceLabel;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCaseNo() { return caseNo; }
        public void setCaseNo(String caseNo) { this.caseNo = caseNo; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public String getDoctorName() { return doctorName; }
        public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
        public String getVisitDate() { return visitDate; }
        public void setVisitDate(String visitDate) { this.visitDate = visitDate; }
        public String getChiefComplaint() { return chiefComplaint; }
        public void setChiefComplaint(String chiefComplaint) { this.chiefComplaint = chiefComplaint; }
        public List<String> getSymptoms() { return symptoms; }
        public void setSymptoms(List<String> symptoms) { this.symptoms = symptoms; }
        public String getTonguePulse() { return tonguePulse; }
        public void setTonguePulse(String tonguePulse) { this.tonguePulse = tonguePulse; }
        public String getDiagnosis() { return diagnosis; }
        public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
        public String getTreatment() { return treatment; }
        public void setTreatment(String treatment) { this.treatment = treatment; }
        public String getPrescription() { return prescription; }
        public void setPrescription(String prescription) { this.prescription = prescription; }
        public String getSourceLabel() { return sourceLabel; }
        public void setSourceLabel(String sourceLabel) { this.sourceLabel = sourceLabel; }
    }

    public static class SimulationCaseVO {
        private Long id;
        private String name;
        private String patientName;
        private int age;
        private String gender;
        private String description;
        private String chiefComplaint;
        private String difficulty;
        private String sourceCaseNo;
        private String examPaper;
        private List<LabelValueVO> vitals;
        private List<LabelValueVO> findings;
        private AnswerVO answer;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getChiefComplaint() { return chiefComplaint; }
        public void setChiefComplaint(String chiefComplaint) { this.chiefComplaint = chiefComplaint; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public String getSourceCaseNo() { return sourceCaseNo; }
        public void setSourceCaseNo(String sourceCaseNo) { this.sourceCaseNo = sourceCaseNo; }
        public String getExamPaper() { return examPaper; }
        public void setExamPaper(String examPaper) { this.examPaper = examPaper; }
        public List<LabelValueVO> getVitals() { return vitals; }
        public void setVitals(List<LabelValueVO> vitals) { this.vitals = vitals; }
        public List<LabelValueVO> getFindings() { return findings; }
        public void setFindings(List<LabelValueVO> findings) { this.findings = findings; }
        public AnswerVO getAnswer() { return answer; }
        public void setAnswer(AnswerVO answer) { this.answer = answer; }
    }

    public static class LabelValueVO {
        private String title;
        private String content;

        public LabelValueVO() {
        }

        public LabelValueVO(String title, String content) {
            this.title = title;
            this.content = content;
        }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public static class AnswerVO {
        private String syndrome;
        private List<String> evidence;
        private String treatment;
        private String prescription;

        public AnswerVO() {
        }

        public AnswerVO(String syndrome, List<String> evidence, String treatment, String prescription) {
            this.syndrome = syndrome;
            this.evidence = evidence;
            this.treatment = treatment;
            this.prescription = prescription;
        }

        public String getSyndrome() { return syndrome; }
        public void setSyndrome(String syndrome) { this.syndrome = syndrome; }
        public List<String> getEvidence() { return evidence; }
        public void setEvidence(List<String> evidence) { this.evidence = evidence; }
        public String getTreatment() { return treatment; }
        public void setTreatment(String treatment) { this.treatment = treatment; }
        public String getPrescription() { return prescription; }
        public void setPrescription(String prescription) { this.prescription = prescription; }
    }
}
