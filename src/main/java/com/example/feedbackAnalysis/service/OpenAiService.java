package com.example.feedbackAnalysis.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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

    // The fixed instructions + worked examples (categories, JSON
    // array format, etc). This is the same for every batch - only the
    // numbered list of messages changes per request.
    private final String instructions = new FeedbackAnalysisPrompt().getInstructions();

    public OpenAiService(ChatClient.Builder builder) {
        // We would normally set temperature=0 here to make the AI's
        // answers as consistent as possible (same feedback -> same
        // classification every time). However, the model this project
        // is using does not allow changing temperature at all - it
        // only supports its own default (1) and rejects any other
        // value with an error. So we simply use the model's default
        // settings instead. Consistency is still helped by the
        // detailed prompt and worked examples in
        // FeedbackAnalysisPrompt, just not by this setting.
        this.chatClient = builder.build();
    }

    /**
     * Takes a list of already-analysed feedback (for a chosen date range)
     * and asks the model to write one short, easy-to-read paragraph
     * summarizing it - main themes, overall mood, anything urgent.
     * This is plain text meant to be shown directly on a page (not a file).
     */
    public String generateSummary(List<FeedbackAnalysis> analyses) {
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
     * Sends an ENTIRE batch of feedback messages to the model in a
     * single request (instead of one request per message), and maps
     * the JSON array response back into a list of FeedbackAnalysis
     * objects, in the same order as {@code feedbacks}.
     *
     * Note: the returned FeedbackAnalysis objects do not have their
     * Feedback association set; the caller is responsible for that.
     *
     * @throws AiServiceException if the AI can't be reached, or its
     *         response can't be understood (wrong count of results,
     *         missing/duplicate index, invalid JSON, etc.)
     */
    public List<FeedbackAnalysis> analyzeFeedbackBatch(List<Feedback> feedbacks) {
        if (feedbacks.isEmpty()) {
            return List.of();
        }

        // Number each message ("1. ...", "2. ...") so the prompt can
        // ask the AI to tag each result with a matching "index" - that
        // way we can correctly match up results even if the AI doesn't
        // return them in the exact same order we sent them.
        StringBuilder numberedMessages = new StringBuilder();
        for (int i = 0; i < feedbacks.size(); i++) {
            numberedMessages.append(i + 1).append(". ").append(feedbacks.get(i).getMessage()).append("\n");
        }

        String rawResponse;
        try {
            rawResponse = chatClient.prompt()
                    .system(instructions)
                    .user(numberedMessages.toString())
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("OpenAI call failed in analyzeFeedbackBatch()", e);
            throw new AiServiceException("Could not reach the AI service while analyzing feedback. Please check your OPENAI_API_KEY in .env and try again.", e);
        }

        List<FeedbackAnalysis> analyses = parseBatchResponse(rawResponse, feedbacks.size());
        log.info("Analyzed a batch of {} feedback items in a single AI call", feedbacks.size());
        return analyses;
    }

    /**
     * Parses the AI's JSON array response into a list of
     * FeedbackAnalysis objects, ordered to match the original
     * messages (using each result's "index" field, NOT just the order
     * the AI happened to write them in).
     */
    private List<FeedbackAnalysis> parseBatchResponse(String rawResponse, int expectedCount) {
        try {
            String json = stripCodeFences(rawResponse);
            JsonNode arrayNode = objectMapper.readTree(json);

            if (!arrayNode.isArray() || arrayNode.size() != expectedCount) {
                throw new AiServiceException("The AI returned " + arrayNode.size()
                        + " result(s) for a batch of " + expectedCount + " message(s).");
            }

            FeedbackAnalysis[] analyses = new FeedbackAnalysis[expectedCount];

            for (JsonNode node : arrayNode) {
                int index = node.get("index").asInt();
                if (index < 1 || index > expectedCount || analyses[index - 1] != null) {
                    throw new AiServiceException("The AI returned a missing or duplicate index: " + index);
                }
                analyses[index - 1] = buildAnalysis(node);
            }

            return Arrays.asList(analyses);
        } catch (AiServiceException e) {
            throw e;
        } catch (Exception e) {
            // This means the AI replied, but not in the JSON shape we
            // expected - we treat that the same way as not being able
            // to reach the AI at all, so the rest of the app can
            // handle both cases with one simple catch block.
            log.error("Could not understand the AI's batch response: {}", rawResponse, e);
            throw new AiServiceException("The AI returned an unexpected response and it could not be understood. Please try again.", e);
        }
    }

    private FeedbackAnalysis buildAnalysis(JsonNode node) {
        FeedbackAnalysis analysis = new FeedbackAnalysis();
        analysis.setCategory(parseCategory(node.get("category").asText()));
        analysis.setSentiment(Sentiment.valueOf(node.get("sentiment").asText().trim().toUpperCase()));
        analysis.setUrgency(Urgency.valueOf(node.get("urgency").asText().trim().toUpperCase()));
        analysis.setTheme(node.get("theme").asText());
        // The prompt already asks the AI to keep this to 20 words or
        // fewer, but we can't fully rely on it to always listen - so
        // we cut it down ourselves too, just in case.
        analysis.setReasoning(limitToWords(node.get("reasoning").asText(), 20));
        return analysis;
    }

    /**
     * Keeps only the first {@code maxWords} words of the given text.
     * Used to guarantee the "reasoning" field never comes back longer
     * than we asked for, even if the AI doesn't follow the word-limit
     * instruction in the prompt.
     */
    private String limitToWords(String text, int maxWords) {
        String[] words = text.trim().split("\\s+");
        if (words.length <= maxWords) {
            return text.trim();
        }
        return String.join(" ", new ArrayList<>(Arrays.asList(words).subList(0, maxWords))) + "...";
    }

    /**
     * Turns the AI's free-text category (e.g. "UI/UX", "Login &
     * Account") into the matching Category enum constant (e.g.
     * UI_UX, IAM) by uppercasing it and swapping spaces/slashes for
     * underscores, since that's how the enum constants are named.
     */
    private Category parseCategory(String raw) {
        String normalized = raw.trim().toUpperCase().replace("/", "_").replace(" ", "_");
        return Category.valueOf(normalized);
    }

    /**
     * Some models wrap their JSON reply in a Markdown code block (for
     * example ```json ... ```), even when explicitly asked not to.
     * This strips that wrapping off, if present, so the rest of the
     * code can always assume it's looking at plain JSON.
     */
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
