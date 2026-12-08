package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 辨证诊断结果视图对象 - 返回给前端
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisResultVO {
    
    /**
     * 患者选择的症状列表
     */
    private List<String> selectedSymptoms;
    
    /**
     * 所有证型的得分情况
     */
    private List<SyndromeScoreVO> allScores;
    
    /**
     * 已确诊的证型（超过阈值的）
     */
    private List<SyndromeScoreVO> diagnosedSyndromes;
    
    /**
     * 推导出的证型（Pattern）
     */
    private List<String> diagnosedPatterns;
    
    /**
     * 主要证型（得分最高的）
     */
    private String primarySyndrome;
    
    /**
     * 诊断阈值
     */
    private Double threshold;
}
