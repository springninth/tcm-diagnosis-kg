package org.blsys.zyzstp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.model.GraphEdge;
import org.blsys.zyzstp.model.GraphNode;
import org.blsys.zyzstp.model.KnowledgeGraph;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.Properties;
import java.util.Arrays;

@Slf4j
@Service
@RequiredArgsConstructor
public class GraphService {

    private final DataEngine dataEngine;

    public KnowledgeGraph getSubgraph(List<String> syndromeNames) {
        if (syndromeNames == null || syndromeNames.isEmpty()) {
            log.warn("症状列表为空");
            return new KnowledgeGraph(new ArrayList<>(), new ArrayList<>());
        }

        log.info("开始构建子图谱，症状列表: {}", syndromeNames);
        log.warn("知识图谱中可能不包含证素节点，将返回示例图谱数据");
        return buildSampleGraph(syndromeNames);
    }

    private KnowledgeGraph buildSampleGraph(List<String> symptomNames) {
        List<GraphNode> nodes = new ArrayList<>();
        List<GraphEdge> edges = new ArrayList<>();
        
        int nodeIdCounter = 1;
        
        // 1. 根据症状得到多个证型（最多3个）
        List<String> patternNames = buildPatternNames(symptomNames);
        List<String> patternNodeIds = new ArrayList<>();
        
        for (String patternName : patternNames) {
            String nodeId = "pattern_" + nodeIdCounter++;
            patternNodeIds.add(nodeId);
            nodes.add(new GraphNode(nodeId, patternName, "证型", new HashMap<>()));
        }
        
        // 2. 根据症状得到对应的证素（通过知识图谱），并收集所有证素
        Map<String, Set<String>> symptomToSyndromeMap = getSymptomToSyndromeMapping(symptomNames);
        Set<String> allSyndromes = new HashSet<>();
        
        // 收集所有证素
        for (String symptomName : symptomNames) {
            Set<String> syndromes = symptomToSyndromeMap.get(symptomName);
            if (syndromes != null) {
                allSyndromes.addAll(syndromes);
            }
        }
        
        // 统计每个证素被多少个症状关联
        Map<String, Integer> syndromeFrequency = new HashMap<>();
        for (String syndrome : allSyndromes) {
            int count = 0;
            for (String symptomName : symptomNames) {
                Set<String> syndromes = symptomToSyndromeMap.get(symptomName);
                if (syndromes != null && syndromes.contains(syndrome)) {
                    count++;
                }
            }
            syndromeFrequency.put(syndrome, count);
        }
        
        // 按关联频率排序，只取前6个证素
        List<String> topSyndromes = syndromeFrequency.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(6) // 改为6个
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        log.info("所有证素按关联频率排序: {}", syndromeFrequency.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList()));
        log.info("选择的前6个证素: {}", topSyndromes);
        
        // 3. 建立症状-证型-证素的精确对应关系
        Map<String, Set<String>> patternToSyndromes = new HashMap<>(); // 证型 → 证素
        Map<String, String> syndromeNodeIds = new HashMap<>();
        
        // 为每个证型找到对应的证素
        for (String patternName : patternNames) {
            Set<String> relatedSyndromes = new HashSet<>();
            
            // 找到哪些症状对应这个证型
            for (String symptomName : symptomNames) {
                String normalizedSyndrome = normalizeSyndrome(symptomName);
                Set<String> patterns = dataEngine.getSyndromePatternMapping().get(normalizedSyndrome);
                
                if (patterns != null && patterns.contains(patternName)) {
                    // 这个症状对应这个证型，获取该症状的证素
                    Set<String> syndromes = symptomToSyndromeMap.get(symptomName);
                    if (syndromes != null) {
                        relatedSyndromes.addAll(syndromes);
                    }
                }
            }
            
            patternToSyndromes.put(patternName, relatedSyndromes);
            log.info("证型 {} 对应的证素: {}", patternName, relatedSyndromes);
        }
        
        // 收集所有需要创建的证素（去重）
        Set<String> allNeededSyndromes = new HashSet<>();
        for (Set<String> syndromes : patternToSyndromes.values()) {
            allNeededSyndromes.addAll(syndromes);
        }
        
        // 创建证素节点（每个证素只创建一个节点）
        for (String syndrome : allNeededSyndromes) {
            String nodeId = "syndrome_" + nodeIdCounter++;
            syndromeNodeIds.put(syndrome, nodeId);
            nodes.add(new GraphNode(nodeId, syndrome, "证素", new HashMap<>()));
        }
        
        // 建立精确的连接关系（多个证型可以连接到同一个证素节点）
        for (String patternName : patternNames) {
            String patternNodeId = "pattern_" + (patternNames.indexOf(patternName) + 1);
            
            Set<String> relatedSyndromes = patternToSyndromes.get(patternName);
            for (String syndrome : relatedSyndromes) {
                String syndromeNodeId = syndromeNodeIds.get(syndrome);
                if (syndromeNodeId != null) {
                    edges.add(new GraphEdge(patternNodeId, syndromeNodeId, "组成"));
                }
            }
        }
        
        // 4. 连接证素到症状（只连接前3个证素相关的症状）
        for (String symptomName : symptomNames) {
            Set<String> syndromes = symptomToSyndromeMap.get(symptomName);
            if (syndromes != null) {
                for (String syndrome : syndromes) {
                    if (syndromeNodeIds.containsKey(syndrome)) {
                        String symptomNodeId = "symptom_" + nodeIdCounter++;
                        nodes.add(new GraphNode(symptomNodeId, symptomName, "症状", new HashMap<>()));
                        edges.add(new GraphEdge(syndromeNodeIds.get(syndrome), symptomNodeId, "表现为"));
                        break; // 每个症状只连接一次
                    }
                }
            }
        }
        
        log.info("构建图谱完成: {} 个节点, {} 条边", nodes.size(), edges.size());
        log.info("图谱结构: 证型({}) → 证素({}) → 症状({})", 
                patternNames.size(), allNeededSyndromes.size(), symptomNames.size());
        
        return new KnowledgeGraph(nodes, edges);
    }
    
    private Map<String, Set<String>> getSymptomToSyndromeMapping(List<String> symptoms) {
        Map<String, Set<String>> mapping = new HashMap<>();
        
        // 从knowledge_graph.json中读取症状-证素关系
        List<GraphEdge> edges = dataEngine.getGraphEdges();
        List<GraphNode> nodes = dataEngine.getGraphNodes();
        
        // 创建节点ID到名称的映射
        Map<String, String> idToName = new HashMap<>();
        Map<String, String> nameToId = new HashMap<>();
        
        for (GraphNode node : nodes) {
            idToName.put(node.getId(), node.getName());
            nameToId.put(node.getName(), node.getId());
        }
        
        // 查找症状到证素的关系
        for (String symptom : symptoms) {
            Set<String> syndromes = new HashSet<>();
            
            // 查找症状节点ID
            String symptomId = nameToId.get(symptom);
            if (symptomId != null) {
                // 查找从症状出发的边
                for (GraphEdge edge : edges) {
                    if (edge.getSource().equals(symptomId)) {
                        String targetId = edge.getTarget();
                        String targetName = idToName.get(targetId);
                        
                        // 检查目标是否是证素（根据节点类别）
                        GraphNode targetNode = nodes.stream()
                                .filter(n -> n.getId().equals(targetId))
                                .findFirst()
                                .orElse(null);
                        
                        if (targetNode != null && "证素".equals(targetNode.getCategory())) {
                            syndromes.add(targetName);
                            log.info("从知识图谱找到关系: {} → {} (关系: {})", 
                                    symptom, targetName, edge.getRelationship());
                        }
                    }
                }
            }
            
            // 如果在知识图谱中没找到，回退到矩阵计算
            if (syndromes.isEmpty()) {
                log.warn("症状 {} 在知识图谱中未找到，使用矩阵计算", symptom);
                syndromes = getSyndromesFromMatrix(symptom);
            }
            
            mapping.put(symptom, syndromes);
            log.info("症状 {} 对应的证素: {}", symptom, syndromes);
        }
        
        return mapping;
    }
    
    private Set<String> getSyndromesFromMatrix(String symptom) {
        Set<String> syndromes = new HashSet<>();
        Map<String, Map<String, Double>> matrix = dataEngine.getSymptomSyndromeMatrix();
        Map<String, Double> syndromeScores = matrix.get(symptom);
        
        if (syndromeScores != null) {
            // 按得分排序，直接取前3个（不管得分多少）
            List<Map.Entry<String, Double>> sortedEntries = syndromeScores.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .limit(3) // 直接取前3个
                    .collect(Collectors.toList());
            
            for (Map.Entry<String, Double> entry : sortedEntries) {
                syndromes.add(entry.getKey());
                log.info("症状 {} → 证素: {} (得分: {})", symptom, entry.getKey(), entry.getValue());
            }
        }
        
        return syndromes;
    }

    private List<String> buildPatternNames(List<String> syndromeNames) {
        if (syndromeNames == null || syndromeNames.isEmpty()) {
            return Arrays.asList("证型");
        }

        // 直接使用症状-证型映射
        Map<String, Set<String>> mapping = dataEngine.getSyndromePatternMapping();
        log.info("症状-证型映射加载状态: {}", mapping != null ? "已加载" + mapping.size() + "个映射" : "未加载");
        
        if (mapping == null || mapping.isEmpty()) {
            log.warn("症状-证型映射未加载，使用默认方式");
            return Arrays.asList(String.join("+", syndromeNames.stream().limit(3).collect(Collectors.toList())));
        }

        // 统计每个证型出现的频率
        Map<String, Integer> patternFrequency = new HashMap<>();
        
        for (String syndromeName : syndromeNames) {
            String normalizedSyndrome = normalizeSyndrome(syndromeName);
            log.info("处理症状: {} -> {}", syndromeName, normalizedSyndrome);
            
            Set<String> patterns = mapping.get(normalizedSyndrome);
            if (patterns != null) {
                for (String pattern : patterns) {
                    patternFrequency.put(pattern, patternFrequency.getOrDefault(pattern, 0) + 1);
                }
                log.info("症状 {} 对应的证型: {}", normalizedSyndrome, patterns);
            } else {
                log.warn("症状 {} 在映射表中未找到", normalizedSyndrome);
                // 调试：检查映射表中有哪些症状
                if (syndromeNames.indexOf(syndromeName) == 0) {
                    log.info("映射表中的前10个症状: {}", 
                            mapping.keySet().stream().limit(10).collect(Collectors.toList()));
                }
            }
        }

        log.info("证型频率统计: {}", patternFrequency);

        if (patternFrequency.isEmpty()) {
            log.warn("未找到匹配的证型，使用默认方式");
            return Arrays.asList(String.join("+", syndromeNames.stream().limit(3).collect(Collectors.toList())));
        }

        // 按频率排序，找出最高频的证型
        List<Map.Entry<String, Integer>> sortedPatterns = patternFrequency.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList());

        // 检查是否有证型被超过5个症状对应
        boolean hasHighFrequencyPattern = sortedPatterns.stream()
                .anyMatch(entry -> entry.getValue() >= 5);

        List<String> topPatterns;
        
        if (hasHighFrequencyPattern) {
            // 如果有证型被超过5个症状对应，选择对应最多的前3个
            topPatterns = sortedPatterns.stream()
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            log.info("有证型被超过5个症状对应，选择前3个证型");
        } else {
            // 否则，只选择被超过2个症状对应的证型，最多取前3个
            topPatterns = sortedPatterns.stream()
                    .filter(entry -> entry.getValue() >= 2) // 被超过2个症状对应
                    .limit(3) // 最多3个
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            
            // 如果没有证型被超过2个症状对应，则选择频率最高的前3个
            if (topPatterns.isEmpty()) {
                topPatterns = sortedPatterns.stream()
                        .limit(3)
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toList());
                log.info("没有证型被超过2个症状对应，选择频率最高的前3个");
            } else {
                log.info("选择被超过2个症状对应的证型");
            }
        }

        log.info("最终选择的证型: {} (被症状对应次数: {})", 
                topPatterns, 
                topPatterns.stream().map(p -> patternFrequency.get(p)).collect(Collectors.toList()));
        
        return topPatterns;
    }

    private String buildPatternName(List<String> syndromeNames) {
        if (syndromeNames == null || syndromeNames.isEmpty()) {
            return "证型";
        }

        // 直接使用症状-证型映射
        Map<String, Set<String>> mapping = dataEngine.getSyndromePatternMapping();
        log.info("症状-证型映射加载状态: {}", mapping != null ? "已加载" + mapping.size() + "个映射" : "未加载");
        
        if (mapping == null || mapping.isEmpty()) {
            log.warn("症状-证型映射未加载，使用默认方式");
            return String.join("+", syndromeNames.stream().limit(3).collect(Collectors.toList()));
        }

        // 统计每个证型出现的频率
        Map<String, Integer> patternFrequency = new HashMap<>();
        
        for (String syndromeName : syndromeNames) {
            String normalizedSyndrome = normalizeSyndrome(syndromeName);
            log.info("处理症状: {} -> {}", syndromeName, normalizedSyndrome);
            
            Set<String> patterns = mapping.get(normalizedSyndrome);
            if (patterns != null) {
                for (String pattern : patterns) {
                    patternFrequency.put(pattern, patternFrequency.getOrDefault(pattern, 0) + 1);
                }
                log.info("症状 {} 对应的证型: {}", normalizedSyndrome, patterns);
            } else {
                log.warn("症状 {} 在映射表中未找到", normalizedSyndrome);
            }
        }

        log.info("证型频率统计: {}", patternFrequency);

        if (patternFrequency.isEmpty()) {
            log.warn("未找到匹配的证型，使用默认方式");
            return String.join("+", syndromeNames.stream().limit(3).collect(Collectors.toList()));
        }

        // 按频率排序，找出最高频的证型
        List<Map.Entry<String, Integer>> sortedPatterns = patternFrequency.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList());

        int maxFrequency = sortedPatterns.get(0).getValue();
        
        // 找出所有最高频的证型
        List<String> topPatterns = sortedPatterns.stream()
                .filter(entry -> entry.getValue() == maxFrequency)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        // 如果有多个最高频，选择前两个
        List<String> finalPatterns = topPatterns.stream()
                .limit(2)
                .collect(Collectors.toList());

        String result = String.join("+", finalPatterns);
        log.info("最终证型: {} (最高频: {}次, 选择的证型: {})", result, maxFrequency, finalPatterns);
        
        return result;
    }
    
    private String normalizeSyndrome(String syndrome) {
        if (syndrome == null) {
            return "";
        }
        String s = syndrome.trim();
        if (s.equals("气喘")) {
            return "喘息";
        }
        return s;
    }

    public KnowledgeGraph getFullGraph() {
        return new KnowledgeGraph(dataEngine.getGraphNodes(), dataEngine.getGraphEdges());
    }
}
