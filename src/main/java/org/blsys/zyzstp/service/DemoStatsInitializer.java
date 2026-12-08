package org.blsys.zyzstp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
@DependsOn("databaseBootstrapService")
public class DemoStatsInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final Random rng = new Random();

    private static final String[] PATTERNS = {
        "肺肾气虚证", "阴虚火旺证", "脾虚痰湿证", "肝阳上亢证",
        "心脾两虚证", "风寒表证", "肝气郁结证", "痰浊阻肺证"
    };
    private static final String[] SYMPTOM_POOL = {
        "咳嗽", "气短", "乏力", "头晕", "腰酸", "盗汗", "自汗",
        "失眠", "食欲不振", "胸闷", "心悸", "口干", "便秘", "便溏", "头痛", "耳鸣"
    };

    @PostConstruct
    public void seedIfEmpty() {
        try {
            try { jdbcTemplate.update("SET FOREIGN_KEY_CHECKS = 0"); } catch (Exception ignored) {}
            seedQuestionsIfEmpty();
            seedSimulationCasesIfEmpty();
            seedStudentAnswers();
            try { jdbcTemplate.update("SET FOREIGN_KEY_CHECKS = 1"); } catch (Exception ignored) {}
        } catch (Exception e) {
            log.warn("Demo stats seeding skipped: {}", e.getMessage());
        }
    }

    private void seedQuestionsIfEmpty() {
        try {
            Integer qCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM question", Integer.class);
            if (qCount != null && qCount >= 10) return;

            Object[][] qs = {
                {"single","该患者最可能的证型是？","[{\"key\":\"A\",\"text\":\"肺肾气虚\"},{\"key\":\"B\",\"text\":\"风寒袭肺\"},{\"key\":\"C\",\"text\":\"痰湿蕴肺\"},{\"key\":\"D\",\"text\":\"肝火犯肺\"}]","A","肺肾气虚证表现为咳嗽气短、动则尤甚、腰膝酸软，为肾不纳气之象。",1,"[\"四诊合参\",\"脏腑辨证\"]","肺肾气虚证"},
                {"single","四诊合参中切诊主要是指？","[{\"key\":\"A\",\"text\":\"观察面色\"},{\"key\":\"B\",\"text\":\"听呼吸音\"},{\"key\":\"C\",\"text\":\"切脉与按诊\"},{\"key\":\"D\",\"text\":\"询问病史\"}]","C","切诊包括脉诊和按诊，是中医四诊的重要组成部分。",1,"[\"四诊合参\"]",null},
                {"single","阴虚火旺证的典型舌脉是？","[{\"key\":\"A\",\"text\":\"舌淡苔白，脉沉细\"},{\"key\":\"B\",\"text\":\"舌红少苔，脉细数\"},{\"key\":\"C\",\"text\":\"舌紫暗有瘀点，脉涩\"},{\"key\":\"D\",\"text\":\"舌红苔黄腻，脉滑数\"}]","B","舌红少苔、脉细数是阴虚内热的典型舌脉表现。",1,"[\"阴虚火旺\",\"舌诊\"]","阴虚火旺证"},
                {"single","以下哪项不是脾虚痰湿证的常见症状？","[{\"key\":\"A\",\"text\":\"食欲不振\"},{\"key\":\"B\",\"text\":\"头身困重\"},{\"key\":\"C\",\"text\":\"大便溏薄\"},{\"key\":\"D\",\"text\":\"烦躁易怒\"}]","D","烦躁易怒为肝郁气滞或肝火上炎的表现。",1,"[\"脾虚痰湿\"]","脾虚痰湿证"},
                {"single","肝阳上亢证的辨证要点不包括？","[{\"key\":\"A\",\"text\":\"眩晕耳鸣\"},{\"key\":\"B\",\"text\":\"头重脚轻\"},{\"key\":\"C\",\"text\":\"畏寒肢冷\"},{\"key\":\"D\",\"text\":\"舌红脉弦\"}]","C","畏寒肢冷是阳虚证的表现，不是肝阳上亢的特征。",2,"[\"肝阳上亢\"]","肝阳上亢证"},
                {"multiple","以下哪些属于气虚证的常见表现？（多选）","[{\"key\":\"A\",\"text\":\"少气懒言\"},{\"key\":\"B\",\"text\":\"神疲乏力\"},{\"key\":\"C\",\"text\":\"午后潮热\"},{\"key\":\"D\",\"text\":\"自汗\"}]","A,B,D","气虚证以少气懒言、神疲乏力、自汗为特征。午后潮热是阴虚表现。",1,"[\"气虚证\"]","气虚证"},
                {"multiple","下列哪些属于望诊的内容？（多选）","[{\"key\":\"A\",\"text\":\"观察面色\"},{\"key\":\"B\",\"text\":\"察看舌象\"},{\"key\":\"C\",\"text\":\"听呼吸音\"},{\"key\":\"D\",\"text\":\"观察形体\"}]","A,B,D","望诊是以视觉观察患者全身和局部情况。听呼吸音属于闻诊。",1,"[\"四诊合参\"]",null},
                {"judge","舌红少苔、脉细数是阴虚证的典型表现。",null,"true","阴虚生内热，舌红少苔、脉细数确为阴虚证典型舌脉。",1,"[\"阴虚证\"]","阴虚证"},
                {"multiple","以下哪些属于八纲辨证的内容？（多选）","[{\"key\":\"A\",\"text\":\"阴阳\"},{\"key\":\"B\",\"text\":\"表里\"},{\"key\":\"C\",\"text\":\"寒热\"},{\"key\":\"D\",\"text\":\"脏腑\"}]","A,B,C","八纲辨证为阴阳、表里、寒热、虚实。脏腑辨证与之并列。",1,"[\"八纲辨证\"]",null},
                {"judge","中医认为脾主运化包括运化水谷精微和运化水液。",null,"true","脾主运化确包括运化水谷精微（消化吸收）和运化水液（水液代谢）两方面。",1,"[\"中医基础理论\"]",null},
                {"single","恶寒发热、无汗、头痛、鼻塞流清涕、脉浮紧。证属？","[{\"key\":\"A\",\"text\":\"风寒感冒\"},{\"key\":\"B\",\"text\":\"风热感冒\"},{\"key\":\"C\",\"text\":\"暑湿感冒\"},{\"key\":\"D\",\"text\":\"体虚感冒\"}]","A","恶寒重、无汗、流清涕、脉浮紧为风寒表实证。",1,"[\"风寒表证\"]","风寒表证"},
                {"single","心悸怔忡、失眠多梦、面色萎黄、唇甲色淡。证属？","[{\"key\":\"A\",\"text\":\"心脾两虚\"},{\"key\":\"B\",\"text\":\"心肾不交\"},{\"key\":\"C\",\"text\":\"心血瘀阻\"},{\"key\":\"D\",\"text\":\"痰火扰心\"}]","A","心悸失眠、面黄唇淡为心脾两虚气血不足。",2,"[\"心脾两虚\"]","心脾两虚证"},
                {"single","口干但欲漱水不欲咽，舌紫暗有瘀点，脉涩。病机是？","[{\"key\":\"A\",\"text\":\"血瘀证\"},{\"key\":\"B\",\"text\":\"阴虚内热\"},{\"key\":\"C\",\"text\":\"胃阴不足\"},{\"key\":\"D\",\"text\":\"湿热内蕴\"}]","A","口干欲漱水不欲咽是瘀血特征性表现。",2,"[\"血瘀证\"]","血瘀证"},
                {"single","治未病思想的核心内涵是？","[{\"key\":\"A\",\"text\":\"早期及时治疗\"},{\"key\":\"B\",\"text\":\"预防为主，防重于治\"},{\"key\":\"C\",\"text\":\"使用温补药物\"},{\"key\":\"D\",\"text\":\"针对性治疗症状\"}]","B","治未病包括未病先防、既病防变、瘥后防复。",1,"[\"中医基础理论\"]",null},
                {"single","胸胁胀痛、嗳气则舒、善太息、脉弦。证属？","[{\"key\":\"A\",\"text\":\"肝气郁结\"},{\"key\":\"B\",\"text\":\"肝火上炎\"},{\"key\":\"C\",\"text\":\"肝风内动\"},{\"key\":\"D\",\"text\":\"寒凝肝脉\"}]","A","胸胁胀痛、善太息、脉弦为典型肝气郁结。",1,"[\"肝气郁结\"]","肝气郁结证"},
                {"judge","阳虚证和寒证是同一概念的不同表述。",null,"false","阳虚证属虚寒（阳气不足），寒证分实寒和虚寒，概念不等同。",2,"[\"八纲辨证\"]",null},
                {"single","六味地黄丸主治的证型是？","[{\"key\":\"A\",\"text\":\"肾阳虚\"},{\"key\":\"B\",\"text\":\"肾阴虚\"},{\"key\":\"C\",\"text\":\"肾精不足\"},{\"key\":\"D\",\"text\":\"肾气不固\"}]","B","六味地黄丸为滋补肾阴之经典方。",1,"[\"方剂学\"]","肾阴虚证"},
                {"multiple","以下哪些是痰浊阻肺证的常见表现？（多选）","[{\"key\":\"A\",\"text\":\"咳嗽痰多色白\"},{\"key\":\"B\",\"text\":\"胸闷脘痞\"},{\"key\":\"C\",\"text\":\"痰中带血\"},{\"key\":\"D\",\"text\":\"舌苔白腻\"}]","A,B,D","痰浊阻肺以咳嗽痰多、胸闷、苔白腻为特征。",2,"[\"痰浊阻肺\"]","痰浊阻肺证"},
                {"single","胃脘胀满、嗳气频作、恶心欲呕、苔厚腻脉滑。证属？","[{\"key\":\"A\",\"text\":\"食滞胃脘\"},{\"key\":\"B\",\"text\":\"肝气犯胃\"},{\"key\":\"C\",\"text\":\"脾胃虚寒\"},{\"key\":\"D\",\"text\":\"胃阴不足\"}]","A","胃脘胀满、嗳气恶心、苔厚腻脉滑为食滞胃脘典型表现。",1,"[\"食滞胃脘\"]","食滞胃脘证"},
                {"single","眩晕耳鸣、头重脚轻、腰膝酸软、舌红少津、脉弦细数。证属？","[{\"key\":\"A\",\"text\":\"肝阳上亢\"},{\"key\":\"B\",\"text\":\"气血两虚\"},{\"key\":\"C\",\"text\":\"肾精不足\"},{\"key\":\"D\",\"text\":\"痰浊上扰\"}]","A","眩晕耳鸣、头重脚轻为肝阳上亢；腰膝酸软为肾虚。",2,"[\"肝阳上亢\"]","肝阳上亢证"},
            };
            for (Object[] row : qs) {
                jdbcTemplate.update(
                    "INSERT IGNORE INTO question (question_type,stem,options,correct_answer,analysis,difficulty,knowledge_points,syndrome,deleted,create_time,update_time) VALUES (?,?,?,?,?,?,?,?,0,NOW(),NOW())",
                    row);
            }
            log.info("Questions seeded: {} rows", qs.length);
        } catch (Exception e) {
            log.warn("Question seeding failed: {}", e.getMessage());
        }
    }

    private void seedSimulationCasesIfEmpty() {
        try {
            Integer cCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM simulation_case", Integer.class);
            if (cCount != null && cCount >= 3) return;
            for (int cid = 1; cid <= 6; cid++) {
                jdbcTemplate.update(
                    "INSERT IGNORE INTO simulation_case (id,case_code,case_name,standard_pattern,standard_symptoms,patient_complaint,difficulty,category,tags,is_published,deleted,create_time,update_time) VALUES (?,?,?,?,?,?,?,?,?,1,0,NOW(),NOW())",
                    cid, "SIM-DEMO-00"+cid, "演示病例"+cid,
                    cid<=3?"肺肾气虚证":"阴虚火旺证",
                    "[\"咳嗽\",\"气短\",\"乏力\",\"腰酸\"]",
                    "咳嗽气短反复发作，活动后加重", cid<=2?1:2, "中医四诊训练", "咳嗽,气短"
                );
            }
            log.info("Simulation cases seeded: 6 rows");
        } catch (Exception e) {
            log.warn("Simulation case seeding failed: {}", e.getMessage());
        }
    }

    private void seedStudentAnswers() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_answer WHERE student_id = 4", Integer.class);
            if (count != null && count >= 5) {
                log.info("Demo student_answer already has {} records, skip.", count);
                return;
            }
            if (count != null && count > 0) {
                jdbcTemplate.update("DELETE FROM student_answer WHERE student_id = 4");
            }

            int seeded = 0;
            LocalDateTime base = LocalDateTime.now().minusDays(14);

            Object[][] preset = {
                {"肺肾气虚证","[\"咳嗽\",\"气喘\",\"气短\",\"乏力\",\"自汗\",\"腰酸\"]",85,1,"证型判断准确，四诊信息收集较全面；症状命中5/6；选择题4/5正确；治法已记录；方药已记录。"},
                {"阴虚火旺证","[\"盗汗\",\"手足心热\",\"失眠\",\"口干\",\"头晕\"]",92,1,"辨证精准，阴虚火旺核心症状抓得很准；症状命中5/5；选择题5/5正确；治法已记录；方药已记录。优秀！"},
                {"脾虚痰湿证","[\"食欲不振\",\"乏力\",\"腹胀\",\"便溏\",\"胸闷\"]",78,1,"证型基本正确，痰湿症状收集尚可但遗漏舌脉信息；症状命中4/6；选择题3/5正确；治法已记录。"},
                {"肝阳上亢证","[\"头晕\",\"头痛\",\"耳鸣\",\"失眠\",\"急躁易怒\"]",88,1,"辨证正确，症状命中率高；症状命中5/5；选择题4/5正确；治法已记录；方药已记录。"},
                {"心脾两虚证","[\"心悸\",\"失眠\",\"多梦\",\"食欲不振\",\"乏力\",\"面色萎黄\"]",90,1,"四诊合参到位，心脾两虚辨证准确；症状命中6/6；选择题5/5正确；治法已记录；方药完整。"},
                {"肺肾气虚证","[\"咳嗽\",\"气短\",\"乏力\",\"自汗\"]",65,0,"证型方向正确但遗漏了腰膝酸软等肾虚表现；症状命中3/6；选择题2/5正确；建议加强肾虚证候辨识。"},
                {"肝气郁结证","[\"胸闷\",\"嗳气\",\"情志抑郁\",\"胁痛\"]",72,1,"肝气郁结辨证基本正确；症状命中4/5；选择题3/5正确；治法已记录；方药偏简略。"},
                {"风寒表证","[\"恶寒\",\"发热\",\"头痛\",\"鼻塞\",\"咳嗽\"]",95,1,"表证辨证非常准确，四诊信息完整；症状命中5/5；选择题5/5正确；治法已记录；方药完整。非常优秀！"},
                {"阴虚火旺证","[\"盗汗\",\"口干\",\"手足心热\",\"失眠\",\"多梦\"]",82,1,"阴虚火旺核心症状把握较好；症状命中4/5；选择题4/5正确；治法已记录；方药已记录。"},
                {"脾虚痰湿证","[\"食欲不振\",\"乏力\",\"头身困重\",\"腹胀\"]",60,0,"证型部分正确但未区分脾虚与痰湿的主次关系；症状命中3/6；选择题2/5正确；建议加强四诊合参练习。"},
            };

            for (int i = 0; i < preset.length; i++) {
                String pattern = (String) preset[i][0];
                String symptoms = (String) preset[i][1];
                int score = (Integer) preset[i][2];
                int correct = (Integer) preset[i][3];
                String feedback = (String) preset[i][4];
                LocalDateTime time = base.plusDays(i).plusHours(8 + (i % 8));
                String diagResult = "{\"selectedSymptoms\":"+symptoms+",\"selectedPattern\":\""+pattern+"\",\"symptomScore\":"+(score*28/100)+"}";
                jdbcTemplate.update(
                    "INSERT INTO student_answer (student_id,case_id,selected_symptoms,selected_pattern,score,is_correct,feedback,diagnosis_result,spend_time,deleted,create_time,update_time) VALUES (?,?,?,?,?,?,?,?,?,0,?,?)",
                    4L, (long)(1+(i%6)), symptoms, pattern, (double)score, correct, feedback, diagResult, 180+i*45, time, time);
                seeded++;
            }

            for (int i = 0; i < 20; i++) {
                String pattern = PATTERNS[rng.nextInt(PATTERNS.length)];
                StringBuilder sb = new StringBuilder("[");
                int n = 3+rng.nextInt(4);
                for (int j=0;j<n;j++) { if(j>0)sb.append(","); sb.append("\"").append(SYMPTOM_POOL[rng.nextInt(SYMPTOM_POOL.length)]).append("\""); }
                sb.append("]");
                int score = 55+rng.nextInt(40); int correct = score>=60?1:0;
                String fb = score>=85?"辨证准确，四诊合参到位；治法方药完整。":score>=70?"证型基本正确，症状收集尚可；治法方向吻合。":"证型需再斟酌，部分关键症状遗漏；建议复习相关证型。";
                LocalDateTime time = base.plusDays(rng.nextInt(14)).plusHours(9+rng.nextInt(10));
                jdbcTemplate.update(
                    "INSERT INTO student_answer (student_id,case_id,selected_symptoms,selected_pattern,score,is_correct,feedback,diagnosis_result,spend_time,deleted,create_time,update_time) VALUES (?,?,?,?,?,?,?,?,?,0,?,?)",
                    4L,(long)(1+rng.nextInt(6)),sb.toString(),pattern,(double)score,correct,fb,
                    "{\"selectedSymptoms\":"+sb+",\"selectedPattern\":\""+pattern+"\",\"symptomScore\":"+(10+rng.nextInt(18))+"}",
                    90+rng.nextInt(400),time,time);
                seeded++;
            }

            log.info("Demo student answers seeded: {} records", seeded);
        } catch (Exception e) {
            log.warn("Student answer seeding failed: {}", e.getMessage());
        }
    }
}
