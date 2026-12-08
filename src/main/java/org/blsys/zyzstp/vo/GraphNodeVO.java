package org.blsys.zyzstp.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 知识图谱节点 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphNodeVO {
    
    private String id;
    private String name;
    private String category;
    private Map<String, Object> properties;
}
