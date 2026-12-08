package org.blsys.zyzstp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.blsys.zyzstp.model.GraphEdge;
import org.blsys.zyzstp.model.GraphNode;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
public class DataEngine {

    @Getter
    private Map<String, Map<String, Double>> symptomSyndromeMatrix;
    
    @Getter
    private List<String> allSymptoms;
    
    @Getter
    private List<String> allSyndromes;
    
    @Getter
    private List<String> patternNames;
    
    @Getter
    private Map<String, Set<String>> syndromePatternMapping;
    
    @Getter
    private List<GraphNode> graphNodes;
    
    @Getter
    private List<GraphEdge> graphEdges;
    
    @Getter
    private Map<String, GraphNode> nodeMap;

    @PostConstruct
    public void init() {
        loadMatrix();
        loadPatternNames();
        loadSyndromePatternMapping();
        loadKnowledgeGraph();
        log.info("DataEngine initialized successfully");
    }

    private void loadMatrix() {
        try {
            ClassPathResource resource = new ClassPathResource("Final_Matrix.csv");
            CSVParser parser = CSVFormat.Builder
                    .create(CSVFormat.DEFAULT)
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

            symptomSyndromeMatrix = new LinkedHashMap<>();
            allSymptoms = new ArrayList<>();
            allSyndromes = new ArrayList<>(parser.getHeaderNames());
            allSyndromes.remove(0);

            for (CSVRecord record : parser) {
                String rawSymptom = record.get(0);
                String symptom = normalizeSymptomName(rawSymptom);
                allSymptoms.add(symptom);
                
                Map<String, Double> syndromeScores = new LinkedHashMap<>();
                for (String syndrome : allSyndromes) {
                    try {
                        String value = record.get(syndrome);
                        double score = value.isEmpty() ? 0.0 : Double.parseDouble(value);
                        syndromeScores.put(syndrome, score);
                    } catch (Exception e) {
                        syndromeScores.put(syndrome, 0.0);
                    }
                }

                symptomSyndromeMatrix.put(symptom, syndromeScores);

                if (!rawSymptom.equals(symptom)) {
                    symptomSyndromeMatrix.put(rawSymptom, syndromeScores);
                }
            }

            log.info("Loaded {} symptoms and {} syndromes from CSV", allSymptoms.size(), allSyndromes.size());
        } catch (Exception e) {
            log.error("Failed to load matrix", e);
            throw new RuntimeException("Failed to load diagnosis matrix", e);
        }
    }

    private String normalizeSymptomName(String symptom) {
        if (symptom == null) {
            return "";
        }
        String s = symptom.trim();
        if (s.equals("气喘")) {
            return "喘息";
        }
        return s;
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

    private void loadPatternNames() {
        try {
            ClassPathResource resource = new ClassPathResource("pattern_names.csv");
            CSVParser parser = CSVFormat.Builder
                    .create(CSVFormat.DEFAULT)
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

            patternNames = new ArrayList<>();
            
            for (CSVRecord record : parser) {
                String neo4jLabels = record.get("_neo4j_labels");
                // 只取"症名"类别的行
                if ("症名".equals(neo4jLabels)) {
                    String name = record.get("name");
                    if (name != null && !name.trim().isEmpty()) {
                        patternNames.add(name.trim());
                    }
                }
            }

            log.info("Loaded {} pattern names from CSV", patternNames.size());
        } catch (Exception e) {
            log.error("Failed to load pattern names", e);
            patternNames = new ArrayList<>();
        }
    }
    
    private void loadSyndromePatternMapping() {
        try {
            ClassPathResource resource = new ClassPathResource("证候-证名.csv");
            CSVParser parser = CSVFormat.Builder
                    .create(CSVFormat.DEFAULT)
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

            syndromePatternMapping = new HashMap<>();
            
            for (CSVRecord record : parser) {
                String syndrome = record.get("证候");
                if (syndrome == null || syndrome.trim().isEmpty()) {
                    continue;
                }
                
                syndrome = normalizeSyndrome(syndrome.trim());
                
                // 获取所有非空的证名（按列索引读取，避免重复列名问题）
                Set<String> patterns = new HashSet<>();
                
                // 按列索引读取：第0列是证候，第1-4列是证名
                for (int i = 1; i < record.size(); i++) {
                    String pattern = record.get(i);
                    if (pattern != null && !pattern.trim().isEmpty()) {
                        patterns.add(pattern.trim());
                    }
                }
                
                if (!patterns.isEmpty()) {
                    syndromePatternMapping.put(syndrome, patterns);
                    // 调试日志：打印前10个映射
                    if (syndromePatternMapping.size() <= 10) {
                        log.info("加载映射 {}: {}", syndrome, patterns);
                    }
                }
            }

            log.info("Loaded syndrome-pattern mappings for {} syndromes", syndromePatternMapping.size());
        } catch (Exception e) {
            log.error("Failed to load syndrome-pattern mapping", e);
            syndromePatternMapping = new HashMap<>();
        }
    }

    private void loadKnowledgeGraph() {
        try {
            ClassPathResource resource = new ClassPathResource("knowledge_graph.json");
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(resource.getInputStream());

            graphNodes = new ArrayList<>();
            graphEdges = new ArrayList<>();
            nodeMap = new HashMap<>();

            Iterator<String> networkNames = root.fieldNames();
            while (networkNames.hasNext()) {
                String networkName = networkNames.next();
                JsonNode network = root.get(networkName);
                
                JsonNode nodes = network.get("nodes");
                if (nodes != null && nodes.isArray()) {
                    for (JsonNode node : nodes) {
                        JsonNode data = node.get("data");
                        if (data != null) {
                            String id = data.has("id") ? data.get("id").asText() : "";
                            String name = data.has("name") ? data.get("name").asText() : 
                                         (data.has("shared_name") ? data.get("shared_name").asText() : "");
                            
                            String category = "";
                            if (data.has("_neo4j_labels") && data.get("_neo4j_labels").isArray()) {
                                JsonNode labels = data.get("_neo4j_labels");
                                if (labels.size() > 0) {
                                    category = labels.get(0).asText();
                                }
                            }

                            Map<String, Object> properties = new HashMap<>();
                            data.fields().forEachRemaining(entry -> {
                                if (!entry.getKey().equals("id") && !entry.getKey().equals("name") && 
                                    !entry.getKey().equals("_neo4j_labels")) {
                                    properties.put(entry.getKey(), entry.getValue().asText());
                                }
                            });

                            GraphNode graphNode = new GraphNode(id, name, category, properties);
                            graphNodes.add(graphNode);
                            nodeMap.put(id, graphNode);
                            if (!name.isEmpty()) {
                                nodeMap.put(name, graphNode);
                            }
                        }
                    }
                }

                JsonNode edges = network.get("edges");
                if (edges != null && edges.isArray()) {
                    for (JsonNode edge : edges) {
                        JsonNode data = edge.get("data");
                        if (data != null) {
                            String source = data.has("source") ? data.get("source").asText() : "";
                            String target = data.has("target") ? data.get("target").asText() : "";
                            String relationship = data.has("interaction") ? data.get("interaction").asText() : "related";
                            
                            if (!source.isEmpty() && !target.isEmpty()) {
                                graphEdges.add(new GraphEdge(source, target, relationship));
                            }
                        }
                    }
                }
            }

            log.info("Loaded {} nodes and {} edges from knowledge graph", graphNodes.size(), graphEdges.size());
            
            log.info("前10个节点示例:");
            graphNodes.stream().limit(10).forEach(node -> 
                log.info("  ID: {}, Name: {}, Category: {}", node.getId(), node.getName(), node.getCategory())
            );
            
            log.info("节点映射表中的键示例（前20个）:");
            nodeMap.keySet().stream().limit(20).forEach(key -> 
                log.info("  Key: {}", key)
            );
        } catch (Exception e) {
            log.error("Failed to load knowledge graph", e);
            throw new RuntimeException("Failed to load knowledge graph", e);
        }
    }
}
