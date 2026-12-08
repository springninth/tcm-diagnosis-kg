package org.blsys.zyzstp.converter;

import org.blsys.zyzstp.entity.Syndrome;
import org.blsys.zyzstp.model.SyndromeScore;
import org.blsys.zyzstp.vo.SyndromeScoreVO;
import org.blsys.zyzstp.vo.SyndromeVO;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 证型实体转换器
 */
public class SyndromeConverter {

    public static SyndromeVO toVO(Syndrome entity) {
        if (entity == null) {
            return null;
        }
        return SyndromeVO.builder()
                .id(entity.getId())
                .syndromeCode(entity.getSyndromeCode())
                .syndromeName(entity.getSyndromeName())
                .syndromeType(entity.getSyndromeType())
                .description(entity.getDescription())
                .treatment(entity.getTreatment())
                .prescription(entity.getPrescription())
                .build();
    }

    public static List<SyndromeVO> toVOList(List<Syndrome> entities) {
        if (entities == null) {
            return null;
        }
        return entities.stream()
                .map(SyndromeConverter::toVO)
                .collect(Collectors.toList());
    }

    public static SyndromeScoreVO scoreToVO(SyndromeScore score) {
        if (score == null) {
            return null;
        }
        return SyndromeScoreVO.builder()
                .syndromeName(score.getSyndromeName())
                .score(score.getScore())
                .diagnosed(score.isDiagnosed())
                .build();
    }

    public static List<SyndromeScoreVO> scoreToVOList(List<SyndromeScore> scores) {
        if (scores == null) {
            return null;
        }
        return scores.stream()
                .map(SyndromeConverter::scoreToVO)
                .collect(Collectors.toList());
    }
}
