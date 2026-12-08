package org.blsys.zyzstp.converter;

import org.blsys.zyzstp.model.DiagnosisResult;
import org.blsys.zyzstp.vo.DiagnosisResultVO;
import org.blsys.zyzstp.vo.SyndromeScoreVO;

import java.util.List;

/**
 * 诊断结果转换器
 */
public class DiagnosisResultConverter {

    private static final double DIAGNOSIS_THRESHOLD = 14.0;

    public static DiagnosisResultVO toVO(DiagnosisResult result) {
        if (result == null) {
            return null;
        }

        List<SyndromeScoreVO> allScores = SyndromeConverter.scoreToVOList(result.getAllScores());
        List<SyndromeScoreVO> diagnosedScores = SyndromeConverter.scoreToVOList(result.getDiagnosedSyndromes());

        // 获取主要证型（得分最高的）
        String primarySyndrome = null;
        if (result.getDiagnosedSyndromes() != null && !result.getDiagnosedSyndromes().isEmpty()) {
            primarySyndrome = result.getDiagnosedSyndromes().get(0).getSyndromeName();
        }

        return DiagnosisResultVO.builder()
                .selectedSymptoms(result.getSelectedSymptoms())
                .allScores(allScores)
                .diagnosedSyndromes(diagnosedScores)
                .diagnosedPatterns(result.getDiagnosedPatterns())
                .primarySyndrome(primarySyndrome)
                .threshold(DIAGNOSIS_THRESHOLD)
                .build();
    }
}
