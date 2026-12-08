package org.blsys.zyzstp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.converter.DiagnosisResultConverter;
import org.blsys.zyzstp.converter.SymptomConverter;
import org.blsys.zyzstp.converter.SyndromeConverter;
import org.blsys.zyzstp.entity.Symptom;
import org.blsys.zyzstp.entity.Syndrome;
import org.blsys.zyzstp.entity.SyndromeRule;
import org.blsys.zyzstp.model.DiagnosisResult;
import org.blsys.zyzstp.model.SyndromeScore;
import org.blsys.zyzstp.vo.DiagnosisResultVO;
import org.blsys.zyzstp.vo.SymptomVO;
import org.blsys.zyzstp.vo.SyndromeVO;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 统一辨证推理引擎
 * 替代原 DataEngine + DiagnosisService，基于 MySQL + MyBatis-Plus 实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KnowledgeGraphEngineService {

    private final SymptomService symptomService;
    private final SyndromeService syndromeService;
    private final SyndromeRuleService syndromeRuleService;

    // 诊断阈值：证型得分超过此值视为诊断成立
    private static final double DIAGNOSIS_THRESHOLD = 14.0;
    // 主证所需症状关联数
    private static final int MAIN_PATTERN_THRESHOLD = 5;
    // 次证所需症状关联数
    private static final int SECONDARY_PATTERN_THRESHOLD = 2;

    /**
     * 核心辨证推理算法
     * 输入：患者选择的症状名称列表
     * 输出：完整的辨证结果 VO
     */
    public DiagnosisResultVO diagnose(List<String> selectedSymptomNames) {
        if (CollectionUtils.isEmpty(selectedSymptomNames)) {
            throw new IllegalArgumentException("症状列表不能为空");
        }

        log.info("开始辨证，输入症状: {}", selectedSymptomNames);

        // 1. 查询症状实体，获取ID映射
        List<Symptom> symptoms = symptomService.list(
                new LambdaQueryWrapper<Symptom>()
                        .in(Symptom::getSymptomName, selectedSymptomNames)
                        .eq(Symptom::getDeleted, 0)
        );

        if (CollectionUtils.isEmpty(symptoms)) {
            log.warn("未找到匹配的症状记录: {}", selectedSymptomNames);
            return DiagnosisResultConverter.toVO(buildEmptyResult(selectedSymptomNames));
        }

        Map<Long, String> symptomIdToName = symptoms.stream()
                .collect(Collectors.toMap(Symptom::getId, Symptom::getSymptomName));
        List<Long> symptomIds = new ArrayList<>(symptomIdToName.keySet());

        // 2. 查询所有相关的证候规则（症状-证型权重关系）
        List<SyndromeRule> rules = syndromeRuleService.list(
                new LambdaQueryWrapper<SyndromeRule>()
                        .in(SyndromeRule::getSymptomId, symptomIds)
                        .eq(SyndromeRule::getDeleted, 0)
        );

        if (CollectionUtils.isEmpty(rules)) {
            log.warn("未找到症状-证型关联规则");
            return DiagnosisResultConverter.toVO(buildEmptyResult(selectedSymptomNames));
        }

        // 3. 计算每个证型的总分（权重累加算法）
        Map<Long, BigDecimal> syndromeScores = new HashMap<>();
        Map<Long, Set<Long>> syndromeToSymptoms = new HashMap<>();
        Map<Long, List<BigDecimal>> syndromeWeightDetails = new HashMap<>();

        for (SyndromeRule rule : rules) {
            Long syndromeId = rule.getSyndromeId();
            BigDecimal weight = rule.getWeight();

            // 累加得分
            syndromeScores.merge(syndromeId, weight, BigDecimal::add);
            
            // 记录关联的症状
            syndromeToSymptoms.computeIfAbsent(syndromeId, k -> new HashSet<>())
                    .add(rule.getSymptomId());
            
            // 记录权重详情（用于调试）
            syndromeWeightDetails.computeIfAbsent(syndromeId, k -> new ArrayList<>()).add(weight);
        }

        log.debug("证型得分统计: {}", syndromeScores);

        // 4. 转换为评分结果并排序
        List<SyndromeScore> allScores = syndromeScores.entrySet().stream()
                .map(entry -> {
                    Long syndromeId = entry.getKey();
                    BigDecimal score = entry.getValue();
                    
                    // 获取证型详情
                    Syndrome syndrome = syndromeService.getById(syndromeId);
                    String syndromeName = syndrome != null ? syndrome.getSyndromeName() : "未知证型";
                    
                    // 诊断阈值判断
                    boolean diagnosed = score.doubleValue() > DIAGNOSIS_THRESHOLD;
                    
                    return new SyndromeScore(syndromeName, score.doubleValue(), diagnosed);
                })
                .sorted(Comparator.comparingDouble(SyndromeScore::getScore).reversed())
                .collect(Collectors.toList());

        // 5. 获取已诊断的证型（前3个超过阈值的）
        List<SyndromeScore> diagnosedSyndromes = allScores.stream()
                .filter(SyndromeScore::isDiagnosed)
                .limit(3)
                .collect(Collectors.toList());

        // 6. 推导证型（Pattern）
        List<String> diagnosedPatterns = derivePatterns(selectedSymptomNames, syndromeToSymptoms);

        DiagnosisResult result = new DiagnosisResult(
                selectedSymptomNames, 
                allScores, 
                diagnosedSyndromes, 
                diagnosedPatterns
        );

        log.info("辨证完成: {} 个症状 -> {} 个候选证型, {} 个确诊证型, {} 个证型",
                selectedSymptomNames.size(), 
                allScores.size(),
                diagnosedSyndromes.size(),
                diagnosedPatterns.size());

        return DiagnosisResultConverter.toVO(result);
    }

    /**
     * 证型推导算法
     * 基于症状与证型的关联频率，找出最可能的中医证型
     */
    private List<String> derivePatterns(List<String> symptomNames, 
                                       Map<Long, Set<Long>> syndromeToSymptoms) {
        // 统计每个证型（通过症状关联的证素）被多少个症状对应
        Map<Long, Integer> patternFrequency = new HashMap<>();
        
        for (Map.Entry<Long, Set<Long>> entry : syndromeToSymptoms.entrySet()) {
            Long syndromeId = entry.getKey();
            int symptomCount = entry.getValue().size();
            patternFrequency.put(syndromeId, symptomCount);
        }

        // 按频率排序
        List<Map.Entry<Long, Integer>> sortedPatterns = patternFrequency.entrySet()
                .stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList());

        // 判断是否有的证型被超过5个症状对应
        boolean hasHighFrequencyPattern = sortedPatterns.stream()
                .anyMatch(entry -> entry.getValue() >= MAIN_PATTERN_THRESHOLD);

        List<Long> topSyndromeIds;
        
        if (hasHighFrequencyPattern) {
            // 如果有证型被超过5个症状对应，选择对应最多的前3个
            topSyndromeIds = sortedPatterns.stream()
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
        } else {
            // 否则，只选择被超过2个症状对应的证型，最多取前3个
            topSyndromeIds = sortedPatterns.stream()
                    .filter(entry -> entry.getValue() >= SECONDARY_PATTERN_THRESHOLD)
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            
            // 如果没有证型被超过2个症状对应，则选择频率最高的前3个
            if (topSyndromeIds.isEmpty()) {
                topSyndromeIds = sortedPatterns.stream()
                        .limit(3)
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toList());
            }
        }

        // 转换为证型名称
        return topSyndromeIds.stream()
                .map(id -> {
                    Syndrome syndrome = syndromeService.getById(id);
                    return syndrome != null ? syndrome.getSyndromeName() : "";
                })
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * 构建空结果（当查询不到数据时）
     */
    private DiagnosisResult buildEmptyResult(List<String> selectedSymptomNames) {
        return new DiagnosisResult(
                selectedSymptomNames,
                new ArrayList<>(),
                new ArrayList<>(),
                new ArrayList<>()
        );
    }

    /**
     * 获取所有可用症状（用于前端展示）
     * 按常用程度排序
     */
    public List<SymptomVO> getAllSymptoms() {
        List<Symptom> symptoms = symptomService.list(
                new LambdaQueryWrapper<Symptom>()
                        .eq(Symptom::getDeleted, 0)
                        .orderByDesc(Symptom::getIsCommon)
                        .orderByAsc(Symptom::getSymptomCode)
        );
        return SymptomConverter.toVOList(symptoms);
    }

    /**
     * 获取所有证型
     */
    public List<SyndromeVO> getAllSyndromes() {
        List<Syndrome> syndromes = syndromeService.list(
                new LambdaQueryWrapper<Syndrome>()
                        .eq(Syndrome::getDeleted, 0)
                        .orderByAsc(Syndrome::getSyndromeCode)
        );
        return SyndromeConverter.toVOList(syndromes);
    }

    /**
     * 根据症状名称获取症状 VO
     */
    public SymptomVO getSymptomByName(String symptomName) {
        Symptom symptom = symptomService.getOne(
                new LambdaQueryWrapper<Symptom>()
                        .eq(Symptom::getSymptomName, symptomName)
                        .eq(Symptom::getDeleted, 0)
        );
        return SymptomConverter.toVO(symptom);
    }

    /**
     * 根据证型名称获取证型 VO
     */
    public SyndromeVO getSyndromeByName(String syndromeName) {
        Syndrome syndrome = syndromeService.getOne(
                new LambdaQueryWrapper<Syndrome>()
                        .eq(Syndrome::getSyndromeName, syndromeName)
                        .eq(Syndrome::getDeleted, 0)
        );
        return SyndromeConverter.toVO(syndrome);
    }

    /**
     * 获取某症状关联的所有证型规则
     */
    public List<SyndromeRule> getRulesBySymptomId(Long symptomId) {
        return syndromeRuleService.list(
                new LambdaQueryWrapper<SyndromeRule>()
                        .eq(SyndromeRule::getSymptomId, symptomId)
                        .eq(SyndromeRule::getDeleted, 0)
        );
    }

    /**
     * 获取某证型关联的所有症状规则
     */
    public List<SyndromeRule> getRulesBySyndromeId(Long syndromeId) {
        return syndromeRuleService.list(
                new LambdaQueryWrapper<SyndromeRule>()
                        .eq(SyndromeRule::getSyndromeId, syndromeId)
                        .eq(SyndromeRule::getDeleted, 0)
        );
    }

    /**
     * 名称归一化（处理同义词）
     */
    public String normalizeName(String name) {
        if (name == null) {
            return "";
        }
        String s = name.trim();
        if ("气喘".equals(s)) {
            return "喘息";
        }
        return s;
    }
}
