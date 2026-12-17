package com.example.feedbackAnalysis.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;
import com.example.feedbackAnalysis.exception.AiServiceException;

/** Tests how the AI's JSON reply is parsed; the model itself is mocked, so no API key is needed. */
class OpenAiServiceTest {

    private ChatClient chatClient;
    private OpenAiService service;

    @BeforeEach
    void setUp() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(builder.build()).thenReturn(chatClient);
        service = new OpenAiService(builder);
    }

    private void aiReplies(String body) {
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn(body);
    }

    private static Feedback feedback(String message) {
        Feedback feedback = new Feedback();
        feedback.setMessage(message);
        return feedback;
    }

    private static String item(int index, String category, String sentiment, String urgency, String reasoning) {
        return "{\"index\":" + index + ",\"category\":\"" + category + "\",\"sentiment\":\"" + sentiment
                + "\",\"urgency\":\"" + urgency + "\",\"theme\":\"theme " + index
                + "\",\"reasoning\":\"" + reasoning + "\"}";
    }

    @Test
    void emptyBatchReturnsEmptyListWithoutCallingTheModel() {
        assertTrue(service.analyzeFeedbackBatch(List.of()).isEmpty());
    }

    @Test
    void parsesAllFieldsIncludingMultiWordCategories() {
        aiReplies("[" + item(1, "Technical Issue", "negative", "HIGH", "App crashes") + "]");

        List<FeedbackAnalysis> result = service.analyzeFeedbackBatch(List.of(feedback("It crashes")));

        assertEquals(1, result.size());
        assertEquals(Category.TECHNICAL_ISSUE, result.get(0).getCategory());
        assertEquals(Sentiment.NEGATIVE, result.get(0).getSentiment());
        assertEquals(Urgency.HIGH, result.get(0).getUrgency());
        assertEquals("theme 1", result.get(0).getTheme());
    }

    @Test
    void slashInCategoryMapsToEnumConstant() {
        aiReplies("[" + item(1, "UI/UX", "NEUTRAL", "LOW", "Layout") + "]");

        assertEquals(Category.UI_UX, service.analyzeFeedbackBatch(List.of(feedback("x"))).get(0).getCategory());
    }

    @Test
    void resultsAreReorderedByIndex() {
        aiReplies("[" + item(2, "Billing", "NEUTRAL", "LOW", "b") + "," + item(1, "Other", "POSITIVE", "LOW", "a") + "]");

        List<FeedbackAnalysis> result = service.analyzeFeedbackBatch(List.of(feedback("one"), feedback("two")));

        assertEquals(Category.OTHER, result.get(0).getCategory());
        assertEquals(Category.BILLING, result.get(1).getCategory());
    }

    @Test
    void markdownCodeFencesAreStripped() {
        aiReplies("```json\n[" + item(1, "Other", "NEUTRAL", "LOW", "ok") + "]\n```");

        assertEquals(1, service.analyzeFeedbackBatch(List.of(feedback("x"))).size());
    }

    @Test
    void reasoningIsCutToTwentyWords() {
        String longReasoning = String.join(" ", java.util.Collections.nCopies(30, "word"));
        aiReplies("[" + item(1, "Other", "NEUTRAL", "LOW", longReasoning) + "]");

        String reasoning = service.analyzeFeedbackBatch(List.of(feedback("x"))).get(0).getReasoning();

        assertTrue(reasoning.endsWith("..."));
        assertEquals(20, reasoning.replace("...", "").trim().split(" ").length);
    }

    @Test
    void wrongNumberOfResultsIsRejected() {
        aiReplies("[" + item(1, "Other", "NEUTRAL", "LOW", "ok") + "]");

        assertThrows(AiServiceException.class,
                () -> service.analyzeFeedbackBatch(List.of(feedback("one"), feedback("two"))));
    }

    @Test
    void duplicateIndexIsRejected() {
        aiReplies("[" + item(1, "Other", "NEUTRAL", "LOW", "a") + "," + item(1, "Other", "NEUTRAL", "LOW", "b") + "]");

        assertThrows(AiServiceException.class,
                () -> service.analyzeFeedbackBatch(List.of(feedback("one"), feedback("two"))));
    }

    @Test
    void invalidJsonIsReportedAsAiServiceException() {
        aiReplies("this is not json");

        assertThrows(AiServiceException.class, () -> service.analyzeFeedbackBatch(List.of(feedback("x"))));
    }

    @Test
    void unknownCategoryIsReportedAsAiServiceException() {
        aiReplies("[" + item(1, "Weather", "NEUTRAL", "LOW", "ok") + "]");

        assertThrows(AiServiceException.class, () -> service.analyzeFeedbackBatch(List.of(feedback("x"))));
    }

    @Test
    void modelFailureIsWrappedInAiServiceException() {
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content())
                .thenThrow(new RuntimeException("network down"));

        assertThrows(AiServiceException.class, () -> service.analyzeFeedbackBatch(List.of(feedback("x"))));
    }
}
