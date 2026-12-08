package org.blsys.zyzstp.ai;

import lombok.extern.slf4j.Slf4j;
import org.blsys.zyzstp.entity.SimulationCase;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Slf4j
@Service
public class AiFallbackService {

    private static final String[] GENERIC_REPLIES = {
        "嗯，这个感觉已经有一阵子了。",
        "有时候会加重，特别是劳累的时候。",
        "说不太清楚，就是不舒服。",
        "最近确实感觉身体没以前好了。",
        "是有点，不过我以为是正常的。",
        "这个情况我也注意到了，所以来看看。"
    };

    private static final String[] ASK_FOR_DETAIL = {
        "您能再具体说说吗？",
        "这个情况有多久了？",
        "有没有什么让您更不舒服的事？",
        "以前有过类似的情况吗？"
    };

    private final Random rng = new Random();

    /**
     * Fallback when DeepSeek is unavailable: uses keyword matching against simulation case symptoms.
     */
    public String generateReply(SimulationCase simCase, String userMessage, List<DeepSeekClient.ChatMessage> history) {
        log.info("Using fallback AI for case {}", simCase.getCaseCode());
        String userLower = userMessage.toLowerCase();

        // Check if user is declaring diagnosis (trying to submit)
        if (userLower.contains("证") && (userLower.contains("你是") || userLower.contains("辨证") || userLower.contains("诊断"))) {
            return "这个得医生您来诊断，我就是个来看病的，哪懂这些证不证的。";
        }

        // Keyword match against standard symptoms
        if (simCase.getStandardSymptoms() != null) {
            try {
                String symptomsJson = simCase.getStandardSymptoms();
                if (symptomsJson.contains("咳") && (userLower.contains("咳") || userLower.contains("喘") || userLower.contains("呼吸"))) {
                    return pickRandom(new String[]{
                        "咳嗽有一段时间了，有时候干咳，有时候有痰，白色的。喘的话，上楼梯特别明显，走快了就接不上气。",
                        "是啊，咳起来胸口闷闷的，特别是晚上躺下的时候更明显。"
                    });
                }
                if (symptomsJson.contains("乏") && (userLower.contains("累") || userLower.contains("乏") || userLower.contains("没精神") || userLower.contains("无力"))) {
                    return pickRandom(new String[]{
                        "是的，总感觉很累，睡醒了也不解乏，干什么都提不起劲。",
                        "对啊，乏力得很，以前走半小时没事，现在十分钟就累得不行。"
                    });
                }
                if (symptomsJson.contains("腰") && userLower.contains("腰")) {
                    return pickRandom(new String[]{
                        "腰酸得厉害，站久了或者坐久了都受不了，有时候酸得直不起来。",
                        "腰这里又酸又软，早上起来尤其明显。"
                    });
                }
                if (symptomsJson.contains("晕") && userLower.contains("晕")) {
                    return "经常头晕，有时候突然站起来眼前都发黑。";
                }
                if (symptomsJson.contains("汗") && (userLower.contains("汗") || userLower.contains("盗汗") || userLower.contains("出汗"))) {
                    return "晚上睡觉会出汗，有时候一觉醒来枕头都湿了。";
                }
                if (symptomsJson.contains("失眠") || symptomsJson.contains("眠") && userLower.contains("睡")) {
                    return "睡眠不好，老是睡不着，就算睡着了也容易醒，一晚上要醒好几次。";
                }
                if (symptomsJson.contains("纳") || symptomsJson.contains("食") && (userLower.contains("吃") || userLower.contains("胃口") || userLower.contains("食欲"))) {
                    return "胃口不太好，吃什么都觉得没味道，吃一点就饱了。";
                }
            } catch (Exception e) {
                log.warn("Error parsing symptoms JSON for fallback", e);
            }
        }

        // Check if user is asking general inquiry questions
        if (userLower.contains("哪里") || userLower.contains("什么症状") || userLower.contains("怎么不舒服") || userLower.contains("说说") || userLower.contains("什么情况")) {
            return "主要就是" + (simCase.getPatientComplaint() != null ? simCase.getPatientComplaint() : "身体不太舒服") + "，您再细问问吧，我也不知道哪些重要哪些不重要。";
        }

        // Default — mix of generic replies and invitation for detail
        if (history != null && history.size() > 2 && history.size() <= 6) {
            return pickRandom(new String[]{
                "还有啊，我最近睡眠也不太好。",
                "对了医生，我有时候会觉得心慌，也不知道跟这个有关系没。",
                "您问的这些我都尽量说了，您看我这到底是什么毛病？"
            });
        }

        if (rng.nextDouble() < 0.3) {
            return pickRandom(ASK_FOR_DETAIL);
        }
        return pickRandom(GENERIC_REPLIES);
    }

    private String pickRandom(String[] arr) {
        return arr[rng.nextInt(arr.length)];
    }
}
