package org.blsys.zyzstp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.blsys.zyzstp.entity.Symptom;
import org.blsys.zyzstp.entity.Syndrome;
import org.blsys.zyzstp.entity.SyndromeRule;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 知识图谱数据初始化组件
 * 系统启动时自动检查数据库，若为空则从CSV迁移数据
 */
@Component
@RequiredArgsConstructor
@Slf4j
@DependsOn("databaseBootstrapService")
public class KnowledgeGraphDataInitializer implements ApplicationRunner {

    private final SymptomService symptomService;
    private final SyndromeService syndromeService;
    private final SyndromeRuleService syndromeRuleService;

    private static final int BATCH_SIZE = 100;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long symptomCount = symptomService.count();
        long syndromeCount = syndromeService.count();

        if (symptomCount > 0 && syndromeCount > 0) {
            log.info("数据库已有数据: {} 个症状, {} 个证型，跳过初始化", symptomCount, syndromeCount);
            return;
        }

        log.info("数据库为空，开始从 CSV 迁移知识图谱数据...");
        migrateFromCsv();
    }

    @Transactional
    public void migrateFromCsv() {
        try {
            ClassPathResource resource = new ClassPathResource("Final_Matrix.csv");
            if (!resource.exists()) {
                log.error("CSV文件不存在: Final_Matrix.csv");
                return;
            }

            CSVParser parser = CSVFormat.Builder
                    .create(CSVFormat.DEFAULT)
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

            List<String> syndromeNames = new ArrayList<>(parser.getHeaderNames());
            if (syndromeNames.isEmpty()) {
                log.error("CSV文件没有表头");
                return;
            }
            syndromeNames.remove(0); // 移除第一列(症状列)

            log.info("开始迁移证型数据，共 {} 个证型", syndromeNames.size());

            // 1. 批量插入证型(Syndrome)
            Map<String, Long> syndromeIdMap = new HashMap<>();
            Map<String, String> syndromeCodeMap = new HashMap<>();
            List<Syndrome> syndromes = new ArrayList<>();

            for (int i = 0; i < syndromeNames.size(); i++) {
                String syndromeName = normalizeSyndromeName(syndromeNames.get(i));
                Syndrome syndrome = new Syndrome();
                syndrome.setSyndromeCode("S" + String.format("%04d", i + 1));
                syndrome.setSyndromeName(syndromeName);
                syndrome.setSyndromeType("证素");
                syndrome.setDescription("证素：" + syndromeName);
                syndromes.add(syndrome);
                syndromeCodeMap.put(syndromeName, syndrome.getSyndromeCode());

                if (syndromes.size() >= BATCH_SIZE) {
                    syndromeService.saveBatch(syndromes);
                    for (Syndrome s : syndromes) {
                        syndromeIdMap.put(s.getSyndromeName(), s.getId());
                    }
                    syndromes.clear();
                }
            }

            if (!syndromes.isEmpty()) {
                syndromeService.saveBatch(syndromes);
                for (Syndrome s : syndromes) {
                    syndromeIdMap.put(s.getSyndromeName(), s.getId());
                }
            }

            // 重新查询确保ID映射正确
            List<Syndrome> savedSyndromes = syndromeService.list();
            for (Syndrome s : savedSyndromes) {
                syndromeIdMap.put(s.getSyndromeName(), s.getId());
            }

            log.info("证型数据迁移完成，共 {} 个", syndromeIdMap.size());

            // 2. 遍历症状，批量插入
            log.info("开始迁移症状和规则数据...");
            List<Symptom> symptoms = new ArrayList<>();
            List<SyndromeRule> rules = new ArrayList<>();

            int symptomIndex = 0;
            for (CSVRecord record : parser) {
                String rawSymptom = record.get(0);
                String normalizedSymptom = normalizeSymptomName(rawSymptom);

                // 创建症状
                Symptom symptom = new Symptom();
                symptom.setSymptomCode("M" + String.format("%04d", symptomIndex + 1));
                symptom.setSymptomName(normalizedSymptom);
                symptom.setSymptomType("一般症状");
                symptom.setQuestionText("您是否有" + normalizedSymptom + "的症状？");
                symptom.setIsCommon(true);
                symptoms.add(symptom);
                symptomIndex++;

                // 批量插入达到阈值时执行
                if (symptoms.size() >= BATCH_SIZE) {
                    symptomService.saveBatch(symptoms);

                    // 获取刚插入的症状ID，建立规则
                    for (Symptom s : symptoms) {
                        List<SyndromeRule> symptomRules = buildRulesForSymptom(
                                s, record, syndromeNames, syndromeIdMap);
                        rules.addAll(symptomRules);
                    }

                    if (rules.size() >= BATCH_SIZE * 10) {
                        syndromeRuleService.saveBatch(rules);
                        rules.clear();
                    }

                    symptoms.clear();
                }
            }

            // 插入剩余数据
            if (!symptoms.isEmpty()) {
                symptomService.saveBatch(symptoms);
                for (Symptom s : symptoms) {
                    List<SyndromeRule> symptomRules = buildRulesForSymptom(
                            s, null, syndromeNames, syndromeIdMap);
                    if (!CollectionUtils.isEmpty(symptomRules)) {
                        rules.addAll(symptomRules);
                    }
                }
            }

            if (!rules.isEmpty()) {
                syndromeRuleService.saveBatch(rules);
            }

            long finalSymptomCount = symptomService.count();
            long finalSyndromeCount = syndromeService.count();
            long finalRuleCount = syndromeRuleService.count();

            log.info("CSV 数据迁移完成: {} 个症状, {} 个证型, {} 条规则",
                    finalSymptomCount, finalSyndromeCount, finalRuleCount);

        } catch (Exception e) {
            log.error("CSV 数据迁移失败", e);
            throw new RuntimeException("知识图谱数据初始化失败", e);
        }
    }

    private List<SyndromeRule> buildRulesForSymptom(Symptom symptom, CSVRecord record,
                                                     List<String> syndromeNames,
                                                     Map<String, Long> syndromeIdMap) {
        List<SyndromeRule> rules = new ArrayList<>();

        // 如果是批量插入后需要重新查询的，则直接返回空，由外部处理
        if (record == null) {
            return rules;
        }

        for (int i = 0; i < syndromeNames.size(); i++) {
            String syndromeName = normalizeSyndromeName(syndromeNames.get(i));
            String value = record.get(i + 1); // +1 因为第0列是症状名

            double weight = 0.0;
            try {
                weight = value != null && !value.trim().isEmpty() ?
                        Double.parseDouble(value.trim()) : 0.0;
            } catch (NumberFormatException e) {
                weight = 0.0;
            }

            // 只保存权重大于0的规则
            if (weight > 0) {
                Long syndromeId = syndromeIdMap.get(syndromeName);
                if (syndromeId != null && symptom.getId() != null) {
                    SyndromeRule rule = new SyndromeRule();
                    rule.setSymptomId(symptom.getId());
                    rule.setSyndromeId(syndromeId);
                    rule.setWeight(BigDecimal.valueOf(weight));
                    rule.setEvidenceType(weight >= 7.0 ? "main" : (weight >= 3.0 ? "secondary" : "support"));
                    rule.setIsRequired(weight >= 10.0);
                    rules.add(rule);
                }
            }
        }

        return rules;
    }

    private String normalizeSymptomName(String name) {
        if (name == null) {
            return "";
        }
        String s = name.trim();
        if ("气喘".equals(s)) {
            return "喘息";
        }
        return s;
    }

    private String normalizeSyndromeName(String name) {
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
