package org.blsys.zyzstp.converter;

import org.blsys.zyzstp.entity.Symptom;
import org.blsys.zyzstp.vo.SymptomVO;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 症状实体转换器
 */
public class SymptomConverter {

    public static SymptomVO toVO(Symptom entity) {
        if (entity == null) {
            return null;
        }
        return SymptomVO.builder()
                .id(entity.getId())
                .symptomCode(entity.getSymptomCode())
                .symptomName(entity.getSymptomName())
                .symptomType(entity.getSymptomType())
                .description(entity.getDescription())
                .questionText(entity.getQuestionText())
                .isCommon(entity.getIsCommon())
                .build();
    }

    public static List<SymptomVO> toVOList(List<Symptom> entities) {
        if (entities == null) {
            return null;
        }
        return entities.stream()
                .map(SymptomConverter::toVO)
                .collect(Collectors.toList());
    }
}
