package org.blsys.zyzstp.ai;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class DeepSeekClient {

    private final RestClient restClient;
    private final String model;
    private final boolean enabled;

    public DeepSeekClient(
            @Value("${ai.deepseek.base-url}") String baseUrl,
            @Value("${ai.deepseek.api-key}") String apiKey,
            @Value("${ai.deepseek.model}") String model,
            @Value("${ai.deepseek.enabled}") boolean enabled,
            @Value("${ai.deepseek.timeout-ms}") int timeoutMs) {
        this.model = model;
        this.enabled = enabled;
        if (enabled && apiKey != null && !apiKey.isEmpty()) {
            this.restClient = RestClient.builder()
                    .baseUrl(baseUrl)
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .build();
            log.info("DeepSeek client initialized, model={}, baseUrl={}", model, baseUrl);
        } else {
            this.restClient = null;
            log.warn("DeepSeek disabled or API key missing, will use fallback mode");
        }
    }

    public boolean isAvailable() {
        return enabled && restClient != null;
    }

    public String chat(List<ChatMessage> messages) {
        if (!isAvailable()) {
            throw new IllegalStateException("DeepSeek is not available");
        }
        ChatRequest req = new ChatRequest(model, messages);
        try {
            ChatResponse resp = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(req)
                    .retrieve()
                    .body(ChatResponse.class);
            if (resp != null && resp.choices != null && !resp.choices.isEmpty()) {
                return resp.choices.get(0).message.content;
            }
            throw new RuntimeException("Empty response from DeepSeek");
        } catch (Exception e) {
            log.error("DeepSeek API call failed", e);
            String detail = e.getMessage();
            if (detail == null) detail = e.getClass().getSimpleName();
            // Provide actionable hints
            if (detail.contains("Connection refused") || detail.contains("UnknownHostException")) {
                detail = "无法连接 DeepSeek 服务器，请检查服务器网络/防火墙: " + detail;
            } else if (detail.contains("timeout") || detail.contains("Timeout")) {
                detail = "DeepSeek 响应超时，请检查网络延迟: " + detail;
            } else if (detail.contains("SSL") || detail.contains("certificate")) {
                detail = "SSL 证书错误: " + detail;
            } else if (detail.contains("401") || detail.contains("403")) {
                detail = "DeepSeek API Key 无效或已过期";
            }
            throw new RuntimeException(detail, e);
        }
    }

    @Data
    public static class ChatMessage {
        private String role;
        private String content;

        public ChatMessage() {}
        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @Data
    static class ChatRequest {
        private String model;
        private List<ChatMessage> messages;

        ChatRequest(String model, List<ChatMessage> messages) {
            this.model = model;
            this.messages = messages;
        }
    }

    @Data
    static class ChatResponse {
        private List<Choice> choices;

        @Data
        static class Choice {
            private int index;
            private Message message;

            @Data
            static class Message {
                private String role;
                private String content;
            }
        }
    }
}
