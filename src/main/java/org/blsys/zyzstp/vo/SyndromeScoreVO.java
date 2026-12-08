package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 证型评分结果 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyndromeScoreVO {
    
    private String syndromeName;
    private Double score;
    private Boolean diagnosed;
}
