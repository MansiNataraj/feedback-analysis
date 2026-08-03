package com.example.feedbackAnalysis.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;
import com.example.feedbackAnalysis.prompt.FeedbackAnalysisPrompt;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class OpenAiService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String systemPrompt = new FeedbackAnalysisPrompt().getPrompt();

    public OpenAiService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /**
     * Simple passthrough call, used for quick manual testing (e.g. /feedback/call).
     */
    public String getResponse(String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    /**
     * Sends a single feedback message to the model using the classification
     * prompt and maps the JSON response into a FeedbackAnalysis entity.
     * Note: the returned entity does not have its Feedback association set;
     * the caller is responsible for that.
     */
    public FeedbackAnalysis analyzeFeedback(Feedback feedback) {
        String rawResponse = chatClient.prompt()
                .system(systemPrompt)
                .user(feedback.getMessage())
                .call()
                .content();

        return parseAnalysis(rawResponse);
    }

    private FeedbackAnalysis parseAnalysis(String rawResponse) {
        try {
            String json = stripCodeFences(rawResponse);
            JsonNode node = objectMapper.readTree(json);

            FeedbackAnalysis analysis = new FeedbackAnalysis();
            analysis.setCategory(parseCategory(node.get("category").asText()));
            analysis.setSentiment(Sentiment.valueOf(node.get("sentiment").asText().trim().toUpperCase()));
            analysis.setUrgency(Urgency.valueOf(node.get("urgency").asText().trim().toUpperCase()));
            analysis.setTheme(node.get("theme").asText());
            analysis.setReasoning(node.get("reasoning").asText());
            return analysis;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse OpenAI response: " + rawResponse, e);
        }
    }

    private Category parseCategory(String raw) {
        String normalized = raw.trim().toUpperCase().replace("/", "_").replace(" ", "_");
        return Category.valueOf(normalized);
    }

    private String stripCodeFences(String response) {
        String trimmed = response.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```[a-zA-Z]*\\n?", "");
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }
}
