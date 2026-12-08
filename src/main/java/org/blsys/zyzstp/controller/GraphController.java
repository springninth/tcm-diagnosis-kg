package org.blsys.zyzstp.controller;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.model.KnowledgeGraph;
import org.blsys.zyzstp.service.GraphService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/graph")
@RequiredArgsConstructor
public class GraphController {

    private final GraphService graphService;

    @PostMapping("/subgraph")
    public ApiResponse<KnowledgeGraph> getSubgraph(@RequestBody List<String> syndromeNames) {
        try {
            KnowledgeGraph subgraph = graphService.getSubgraph(syndromeNames);
            return ApiResponse.success(subgraph);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @GetMapping("/full")
    public ApiResponse<KnowledgeGraph> getFullGraph() {
        try {
            KnowledgeGraph fullGraph = graphService.getFullGraph();
            return ApiResponse.success(fullGraph);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }
}
