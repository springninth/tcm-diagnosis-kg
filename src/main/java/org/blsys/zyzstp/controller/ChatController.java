package org.blsys.zyzstp.controller;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.model.ChatAnalysisResult;
import org.blsys.zyzstp.service.ChatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/analyze")
    public ApiResponse<ChatAnalysisResult> analyzeMessage(@RequestBody Map<String, Object> request) {
        try {
            String message = (String) request.get("message");
            @SuppressWarnings("unchecked")
            List<String> history = (List<String>) request.getOrDefault("history", List.of());
            
            ChatAnalysisResult result = chatService.analyzeMessage(message, history);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @PostMapping("/extract-symptoms")
    public ApiResponse<List<String>> extractSymptoms(@RequestBody List<String> conversationHistory) {
        try {
            List<String> symptoms = chatService.getAllExtractedSymptoms(conversationHistory);
            return ApiResponse.success(symptoms);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }
}
