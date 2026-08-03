package com.example.feedbackAnalysis.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;
import com.example.feedbackAnalysis.exception.AiServiceException;
import com.example.feedbackAnalysis.prompt.FeedbackAnalysisPrompt;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

// @Slf4j is a Lombok annotation. At compile time, Lombok automatically
// writes this line into the class for us:
//     private static final Logger log = LoggerFactory.getLogger(OpenAiService.class);
// That's the exact same "log" object we were creating by hand before -
// Lombok just saves us from typing that boilerplate line in every
// single class that wants to log something.
@Slf4j
@Service
public class OpenAiService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String systemPrompt = new FeedbackAnalysisPrompt().getPrompt();

    public OpenAiService(ChatClient.Builder builder) {
        // We would normally set temperature=0 here to make the AI's
        // answers as consistent as possible (same feedback -> same
        // classification every time). However, the model this project
        // is using does not allow changing temperature at all - it
        // only supports its own default (1) and rejects any other
        // value with an error. So we simply use the model's default
        // settings instead. Consistency is still helped by the
        // detailed prompt and few-shot examples in
        // FeedbackAnalysisPrompt, just not by this setting.
        this.chatClient = builder.build();
    }

    /**
     * Simple passthrough call, used for quick manual testing (e.g. /feedback/call).
     */
    public String getResponse(String message) {
        try {
            return chatClient.prompt()
                    .user(message)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("OpenAI call failed in getResponse()", e);
            throw new AiServiceException("Could not reach the AI service. Please check your OPENAI_API_KEY in .env and try again.", e);
        }
    }

    /**
     * Takes a list of already-analysed feedback (for a chosen date range)
     * and asks the model to write one short, easy-to-read paragraph
     * summarizing it - main themes, overall mood, anything urgent.
     * This is plain text meant to be shown directly on a page (not a file).
     */
    public String generateSummary(java.util.List<FeedbackAnalysis> analyses) {
        if (analyses.isEmpty()) {
            return "There is no feedback in the selected date range.";
        }

        // Build a simple bullet-point list out of the analysed feedback,
        // one line per item, so the model has something to summarize.
        StringBuilder feedbackList = new StringBuilder();
        for (FeedbackAnalysis analysis : analyses) {
            feedbackList.append("- Theme: ").append(analysis.getTheme())
                    .append(" | Category: ").append(analysis.getCategory())
                    .append(" | Sentiment: ").append(analysis.getSentiment())
                    .append(" | Urgency: ").append(analysis.getUrgency())
                    .append(" | Reason: ").append(analysis.getReasoning())
                    .append("\n");
        }

        String instructions = """
                You are a helpful assistant that writes a short summary for a
                business owner based on a list of already-classified customer
                feedback.
                Write one short paragraph (3-5 sentences) covering:
                - the main themes/topics that came up
                - the overall sentiment (mostly positive, negative, mixed, etc.)
                - anything marked HIGH urgency that needs attention
                Keep the language simple and non-technical.
                """;

        try {
            return chatClient.prompt()
                    .system(instructions)
                    .user(feedbackList.toString())
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("OpenAI call failed in generateSummary()", e);
            throw new AiServiceException("Could not generate the AI summary right now (the AI service could not be reached).", e);
        }
    }

    /**
     * Sends a single feedback message to the model using the classification
     * prompt and maps the JSON response into a FeedbackAnalysis entity.
     * Note: the returned entity does not have its Feedback association set;
     * the caller is responsible for that.
     */
    public FeedbackAnalysis analyzeFeedback(Feedback feedback) {
        String rawResponse;
        try {
            rawResponse = chatClient.prompt()
                    .system(systemPrompt)
                    .user(feedback.getMessage())
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("OpenAI call failed in analyzeFeedback()", e);
            throw new AiServiceException("Could not reach the AI service while analyzing feedback. Please check your OPENAI_API_KEY in .env and try again.", e);
        }

        FeedbackAnalysis analysis = parseAnalysis(rawResponse);
        log.info("Feedback {} classified as {} / {} / {}",
                feedback.getId(), analysis.getCategory(), analysis.getSentiment(), analysis.getUrgency());
        return analysis;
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
            // This means the AI replied, but not in the JSON shape we
            // expected - we treat that the same way as not being able
            // to reach the AI at all, so the rest of the app can
            // handle both cases with one simple catch block.
            log.error("Could not understand the AI's response: {}", rawResponse, e);
            throw new AiServiceException("The AI returned an unexpected response and it could not be understood. Please try again.", e);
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
