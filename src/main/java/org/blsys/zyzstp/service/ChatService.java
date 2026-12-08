package org.blsys.zyzstp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.model.ChatAnalysisResult;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final DataEngine dataEngine;

    public ChatAnalysisResult analyzeMessage(String userMessage, List<String> conversationHistory) {
        List<String> extractedSymptoms = extractSymptoms(userMessage);
        
        String response = generateResponse(userMessage, extractedSymptoms);
        
        List<String> suggestedQuestions = generateSuggestedQuestions(extractedSymptoms);
        
        boolean readyForDiagnosis = extractedSymptoms.size() >= 3;

        log.info("Analyzed message, extracted {} symptoms", extractedSymptoms.size());
        
        return new ChatAnalysisResult(response, extractedSymptoms, suggestedQuestions, readyForDiagnosis);
    }

    private List<String> extractSymptoms(String text) {
        List<String> allSymptoms = dataEngine.getAllSymptoms();
        Set<String> found = new HashSet<>();
        
        // 首先尝试逗号分隔的直接匹配
        List<String> commaSeparated = extractCommaSeparatedSymptoms(text);
        found.addAll(commaSeparated);
        
        // 如果逗号分隔没有找到症状，使用原有的模糊匹配
        if (found.isEmpty()) {
            String normalizedText = text.toLowerCase().replaceAll("\\s+", "");
            
            for (String symptom : allSymptoms) {
                String normalizedSymptom = symptom.toLowerCase().replaceAll("\\s+", "");
                
                if (normalizedText.contains(normalizedSymptom) || 
                    containsSimilar(normalizedText, normalizedSymptom)) {
                    found.add(symptom);
                }
            }
        }
        
        return new ArrayList<>(found);
    }
    
    private List<String> extractCommaSeparatedSymptoms(String text) {
        List<String> allSymptoms = dataEngine.getAllSymptoms();
        List<String> found = new ArrayList<>();
        
        // 支持多种分隔符：中文逗号、英文逗号、顿号、分号、空格、句号
        String[] parts = text.split("[，,、；;\\s。]+");
        
        for (String part : parts) {
            String trimmedPart = part.trim();
            if (trimmedPart.length() < 2) continue; // 忽略太短的词
            
            // 精确匹配
            for (String symptom : allSymptoms) {
                if (symptom.equals(trimmedPart)) {
                    found.add(symptom);
                    break;
                }
            }
            
            // 如果精确匹配不到，尝试包含匹配
            for (String symptom : allSymptoms) {
                if (symptom.contains(trimmedPart) || trimmedPart.contains(symptom)) {
                    if (!found.contains(symptom)) {
                        found.add(symptom);
                    }
                    break;
                }
            }
        }
        
        return found;
    }

    private boolean containsSimilar(String text, String symptom) {
        Map<String, List<String>> synonyms = buildSymptomSynonyms();
        
        for (Map.Entry<String, List<String>> entry : synonyms.entrySet()) {
            if (symptom.contains(entry.getKey())) {
                for (String synonym : entry.getValue()) {
                    if (text.contains(synonym)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private Map<String, List<String>> buildSymptomSynonyms() {
        Map<String, List<String>> synonyms = new HashMap<>();
        synonyms.put("头晕", Arrays.asList("眩晕", "头昏", "晕眩", "头重"));
        synonyms.put("头痛", Arrays.asList("头疼", "偏头痛", "头胀痛"));
        synonyms.put("乏力", Arrays.asList("疲劳", "无力", "倦怠", "疲乏", "没劲"));
        synonyms.put("腰痛", Arrays.asList("腰疼", "腰酸", "腰部疼痛"));
        synonyms.put("恶心", Arrays.asList("想吐", "反胃", "欲呕"));
        synonyms.put("呕吐", Arrays.asList("吐", "呕"));
        synonyms.put("失眠", Arrays.asList("睡不着", "难入睡", "睡眠不好"));
        synonyms.put("心悸", Arrays.asList("心慌", "心跳快", "心跳加速"));
        synonyms.put("气短", Arrays.asList("呼吸困难", "喘不过气", "气促"));
        synonyms.put("水肿", Arrays.asList("浮肿", "肿胀", "肿"));
        synonyms.put("纳差", Arrays.asList("食欲不振", "不想吃", "没胃口"));
        synonyms.put("便秘", Arrays.asList("大便干", "排便困难", "便干"));
        synonyms.put("腹泻", Arrays.asList("拉肚子", "泄泻", "大便稀"));
        synonyms.put("口干", Arrays.asList("口渴", "嘴干"));
        synonyms.put("盗汗", Arrays.asList("夜间出汗", "睡觉出汗"));
        synonyms.put("怕冷", Arrays.asList("畏寒", "恶寒", "怕凉"));
        synonyms.put("发热", Arrays.asList("发烧", "体温高", "热"));
        synonyms.put("咳嗽", Arrays.asList("咳", "干咳"));
        synonyms.put("胸闷", Arrays.asList("胸部闷", "胸口闷"));
        synonyms.put("腹胀", Arrays.asList("肚子胀", "腹部胀满"));
        
        return synonyms;
    }

    private String generateResponse(String userMessage, List<String> symptoms) {
        if (symptoms.isEmpty()) {
            String[] emptyResponses = {
                "我理解您的描述。为了给您提供更准确的分析，能否再详细说说具体有哪些不舒服的地方？比如身体哪个部位不适，什么时候开始的？",
                "感谢您的描述。我想了解更多细节，比如您是否感到头晕、乏力，或者有腰痛、失眠等症状？",
                "好的，我在倾听。能否具体说说您最近的身体状况？比如精神状态、睡眠质量、食欲如何？"
            };
            return emptyResponses[new Random().nextInt(emptyResponses.length)];
        }
        
        StringBuilder response = new StringBuilder();
        
        String[] acknowledgments = {
            "明白了，您提到了",
            "我注意到您有",
            "了解，您出现了",
            "好的，根据您的描述，有"
        };
        response.append(acknowledgments[new Random().nextInt(acknowledgments.length)]);
        response.append(String.join("、", symptoms));
        
        if (symptoms.size() == 1) {
            response.append("的症状。");
        } else {
            response.append("等").append(symptoms.size()).append("个症状。");
        }
        
        response.append(analyzeSymptomPattern(symptoms));
        
        response.append("\n\n");
        
        if (symptoms.size() < 3) {
            response.append("为了更全面地评估您的情况，建议您再补充一些信息：\n");
            List<String> questions = generateContextualQuestions(symptoms);
            for (String q : questions) {
                response.append("• ").append(q).append("\n");
            }
        } else if (symptoms.size() < 5) {
            response.append("目前收集的信息已经比较充分了。");
            response.append("如果还有其他不适，欢迎继续补充。");
            response.append("您也可以直接点击【开始诊断】进行证候分析。");
        } else {
            response.append("您描述得非常详细！这些信息对诊断很有帮助。");
            response.append("建议您现在就可以点击【开始诊断】，系统会为您进行全面的中医证候分析。");
        }
        
        return response.toString();
    }
    
    private String analyzeSymptomPattern(List<String> symptoms) {
        Set<String> categories = new HashSet<>();
        
        for (String symptom : symptoms) {
            if (symptom.contains("头") || symptom.contains("晕") || symptom.contains("眩")) {
                categories.add("头部");
            }
            if (symptom.contains("乏力") || symptom.contains("疲") || symptom.contains("倦")) {
                categories.add("精神");
            }
            if (symptom.contains("腰") || symptom.contains("腿") || symptom.contains("膝")) {
                categories.add("腰腿");
            }
            if (symptom.contains("失眠") || symptom.contains("多梦") || symptom.contains("睡")) {
                categories.add("睡眠");
            }
            if (symptom.contains("食") || symptom.contains("纳") || symptom.contains("恶心") || symptom.contains("呕")) {
                categories.add("消化");
            }
            if (symptom.contains("便") || symptom.contains("泻") || symptom.contains("秘")) {
                categories.add("排泄");
            }
        }
        
        if (categories.size() >= 3) {
            return "这些症状涉及多个方面，提示可能存在整体性的证候。";
        } else if (categories.size() == 2) {
            return "这些症状相互关联，可能反映了某种证候特点。";
        } else if (categories.size() == 1) {
            return "这些症状集中在某一方面。";
        }
        return "";
    }
    
    private List<String> generateContextualQuestions(List<String> currentSymptoms) {
        List<String> questions = new ArrayList<>();
        Set<String> asked = new HashSet<>();
        
        boolean hasHeadSymptom = currentSymptoms.stream().anyMatch(s -> 
            s.contains("头") || s.contains("晕"));
        boolean hasFatigueSymptom = currentSymptoms.stream().anyMatch(s -> 
            s.contains("乏力") || s.contains("疲"));
        boolean hasSleepSymptom = currentSymptoms.stream().anyMatch(s -> 
            s.contains("失眠") || s.contains("睡"));
        boolean hasDigestiveSymptom = currentSymptoms.stream().anyMatch(s -> 
            s.contains("食") || s.contains("恶心") || s.contains("呕"));
        
        if (hasHeadSymptom && !hasFatigueSymptom) {
            questions.add("除了头部不适，是否感到全身乏力或精神不振？");
            asked.add("精神");
        }
        
        if (hasFatigueSymptom && !hasSleepSymptom) {
            questions.add("睡眠质量如何？是否有失眠、多梦或早醒的情况？");
            asked.add("睡眠");
        }
        
        if (!hasDigestiveSymptom && !asked.contains("消化")) {
            questions.add("食欲怎么样？有没有恶心、腹胀或消化不良？");
            asked.add("消化");
        }
        
        if (!asked.contains("排泄")) {
            questions.add("大小便是否正常？有没有尿频、便秘或腹泻？");
        }
        
        if (questions.isEmpty()) {
            questions.add("还有其他不舒服的地方吗？比如腰痛、心悸、水肿等？");
        }
        
        return questions.stream().limit(3).collect(Collectors.toList());
    }

    private List<String> generateSuggestedQuestions(List<String> currentSymptoms) {
        List<String> questions = new ArrayList<>();
        
        if (!hasSymptomCategory(currentSymptoms, "睡眠")) {
            questions.add("睡眠质量如何？是否有失眠或多梦？");
        }
        
        if (!hasSymptomCategory(currentSymptoms, "食欲")) {
            questions.add("食欲怎么样？是否有恶心、呕吐？");
        }
        
        if (!hasSymptomCategory(currentSymptoms, "疼痛")) {
            questions.add("是否有头痛、腰痛或其他部位疼痛？");
        }
        
        if (!hasSymptomCategory(currentSymptoms, "大便")) {
            questions.add("大便情况如何？是否有便秘或腹泻？");
        }
        
        if (!hasSymptomCategory(currentSymptoms, "精神")) {
            questions.add("精神状态如何？是否感到乏力或疲劳？");
        }
        
        return questions.stream().limit(3).collect(Collectors.toList());
    }

    private boolean hasSymptomCategory(List<String> symptoms, String category) {
        Map<String, List<String>> categoryMap = new HashMap<>();
        categoryMap.put("睡眠", Arrays.asList("失眠", "多梦", "易醒", "嗜睡"));
        categoryMap.put("食欲", Arrays.asList("纳差", "恶心", "呕吐", "食欲不振", "厌食"));
        categoryMap.put("疼痛", Arrays.asList("头痛", "腰痛", "胸痛", "腹痛", "关节痛"));
        categoryMap.put("大便", Arrays.asList("便秘", "腹泻", "大便干", "大便稀"));
        categoryMap.put("精神", Arrays.asList("乏力", "疲劳", "倦怠", "精神不振"));
        
        List<String> categorySymptoms = categoryMap.getOrDefault(category, Collections.emptyList());
        
        for (String symptom : symptoms) {
            for (String catSymptom : categorySymptoms) {
                if (symptom.contains(catSymptom)) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<String> getAllExtractedSymptoms(List<String> conversationHistory) {
        Set<String> allSymptoms = new HashSet<>();
        
        for (String message : conversationHistory) {
            allSymptoms.addAll(extractSymptoms(message));
        }
        
        return new ArrayList<>(allSymptoms);
    }
}
