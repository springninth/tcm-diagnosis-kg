package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 证型视图对象 - 返回给前端
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyndromeVO {
    
    private Long id;
    private String syndromeCode;
    private String syndromeName;
    private String syndromeType;
    private String description;
    private String treatment;
    private String prescription;
}
