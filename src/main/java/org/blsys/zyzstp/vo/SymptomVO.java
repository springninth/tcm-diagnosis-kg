package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 症状视图对象 - 返回给前端
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SymptomVO {
    
    private Long id;
    private String symptomCode;
    private String symptomName;
    private String symptomType;
    private String description;
    private String questionText;
    private Boolean isCommon;
}
