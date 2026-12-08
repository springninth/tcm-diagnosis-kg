package org.blsys.zyzstp.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.entity.SimulationCase;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiPatientService {

    private final DeepSeekClient deepSeekClient;
    private final AiFallbackService fallbackService;

    private static final int MAX_HISTORY = 20;
    private static final int MAX_REPLY_CHARS = 150;

    private static final String SYSTEM_PROMPT_TEMPLATE =
        "你正在扮演一位前来中医诊室就诊的患者。\n" +
        "你的基本信息：%s，%s岁，%s。\n" +
        "你的真实病情（医生在问诊结束前不应直接看到）：\n" +
        "  - 主诉：%s\n" +
        "  - 真实症状（按问诊节奏自然透露，不主动全报）：%s\n" +
        "  - 真实证型：%s（绝对不可主动告诉学生）\n" +
        "规则：\n" +
        "  1) 你是患者，不是 AI 助手。只回答与你病情、生活习惯、感受相关的内容。\n" +
        "  2) 学生问到的症状如果属于'真实症状'，可如实描述细节（部位、性质、持续时长、加重因素）；不属于的回答'没有这种感觉'。\n" +
        "  3) 学生不问就不主动透露超过一个未提及的真症状。\n" +
        "  4) 学生若询问'你是什么证'或直接提'证型'，回避并说'医生这要您来辨证呀'。\n" +
        "  5) 回答口语化、第一人称、不要超过" + MAX_REPLY_CHARS + "字。\n" +
        "  6) 如果你觉得学生问得差不多了，可以说'医生您看还需要问什么吗'。";

    public String chat(SimulationCase simCase, List<DeepSeekClient.ChatMessage> history, String userMessage) {
        List<DeepSeekClient.ChatMessage> messages = new ArrayList<>();
        messages.add(new DeepSeekClient.ChatMessage("system", buildSystemPrompt(simCase)));

        // Keep last N turns
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - MAX_HISTORY);
            messages.addAll(history.subList(start, history.size()));
        }

        messages.add(new DeepSeekClient.ChatMessage("user", userMessage));

        if (deepSeekClient.isAvailable()) {
            try {
                String reply = deepSeekClient.chat(messages);
                // Trim if too long
                if (reply != null && reply.length() > MAX_REPLY_CHARS) {
                    reply = reply.substring(0, MAX_REPLY_CHARS);
                }
                return reply;
            } catch (Exception e) {
                log.warn("DeepSeek call failed, falling back to local AI: {}", e.getMessage());
            }
        }

        return fallbackService.generateReply(simCase, userMessage, history);
    }

    private String buildSystemPrompt(SimulationCase simCase) {
        String name = extractPatientName(simCase);
        int age = simCase.getSourceCaseId() != null ? 45 : 38;
        String gender = "男";
        String complaint = simCase.getPatientComplaint() != null ? simCase.getPatientComplaint() : "身体不适";
        String symptoms = simCase.getStandardSymptoms() != null ? simCase.getStandardSymptoms() : "待问诊发现";
        String pattern = simCase.getStandardPattern() != null ? simCase.getStandardPattern() : "待辨证确定";

        return String.format(SYSTEM_PROMPT_TEMPLATE, name, age, gender, complaint, symptoms, pattern);
    }

    private String extractPatientName(SimulationCase simCase) {
        if (simCase.getCaseName() != null && !simCase.getCaseName().isEmpty()) {
            return simCase.getCaseName().replaceAll("的.*|之.*|病例.*|训练.*|复诊.*|初诊.*", "");
        }
        return "李某";
    }
}
