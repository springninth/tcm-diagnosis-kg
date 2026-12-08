package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识图谱边 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphEdgeVO {
    
    private String source;
    private String target;
    private String relation;
}
