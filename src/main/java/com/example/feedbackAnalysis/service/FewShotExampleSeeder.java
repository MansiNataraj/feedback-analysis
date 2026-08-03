package com.example.feedbackAnalysis.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * On startup, this fills the pgvector "example bank" with a small set
 * of hand-labeled feedback messages. Each message gets turned into an
 * embedding (a list of numbers representing its meaning) by Spring AI
 * and saved into the "vector_store" table, alongside its correct
 * category / sentiment / urgency / theme / reasoning.
 *
 * Later, when a brand new piece of feedback needs to be classified,
 * OpenAiService searches this table for the examples whose embeddings
 * are closest in meaning to the new message, and uses those as the
 * few-shot examples in the prompt - instead of always using the same
 * 3 hardcoded ones.
 *
 * We only need to do this seeding once. If the table already has rows
 * (e.g. the app has been started before), we skip it.
 */
@Slf4j
@Component
public class FewShotExampleSeeder implements CommandLineRunner {

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    public FewShotExampleSeeder(VectorStore vectorStore, JdbcTemplate jdbcTemplate) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        Integer existingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vector_store", Integer.class);

        if (existingCount != null && existingCount > 0) {
            log.info("Few-shot example bank already seeded ({} examples) - skipping.", existingCount);
            return;
        }

        log.info("Seeding few-shot example bank with {} labeled examples...", EXAMPLES.size());
        vectorStore.add(EXAMPLES);
        log.info("Finished seeding few-shot example bank.");
    }

    private static Document example(String message, String category, String sentiment,
                                     String urgency, String theme, String reasoning) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("category", category);
        metadata.put("sentiment", sentiment);
        metadata.put("urgency", urgency);
        metadata.put("theme", theme);
        metadata.put("reasoning", reasoning);
        return new Document(message, metadata);
    }

    // A small, hand-written set of already-labeled examples covering
    // each category at least once. Feel free to add more of your own
    // over time - the more (correctly labeled) examples in here, the
    // better the similarity search has to choose from.
    private static final List<Document> EXAMPLES = List.of(
            example(
                    "I was charged twice for my subscription this month and need a refund.",
                    "BILLING", "NEGATIVE", "HIGH", "Duplicate charge",
                    "The customer was billed twice and is asking for money back, which is a billing problem that needs quick attention."
            ),
            example(
                    "My invoice shows a price that doesn't match what I was quoted at signup.",
                    "BILLING", "NEGATIVE", "MEDIUM", "Invoice pricing mismatch",
                    "The customer noticed a discrepancy in billing amounts, which needs review but isn't a system outage."
            ),
            example(
                    "The app keeps crashing every time I try to upload a photo.",
                    "TECHNICAL ISSUE", "NEGATIVE", "HIGH", "App crash on upload",
                    "The customer is reporting a repeatable crash that stops them from using a core feature."
            ),
            example(
                    "I never received the OTP code to log into my account.",
                    "IAM", "NEGATIVE", "HIGH", "OTP not received",
                    "The customer cannot log in at all because the one-time password never arrived, blocking access to their account."
            ),
            example(
                    "Loved the new onboarding flow, super easy to set up my account.",
                    "UI/UX", "POSITIVE", "LOW", "Onboarding experience",
                    "The customer is praising how easy the setup screens were to use, which is positive feedback about the interface."
            ),
            example(
                    "The checkout page is confusing, I couldn't find where to apply my coupon.",
                    "UI/UX", "NEGATIVE", "MEDIUM", "Confusing checkout layout",
                    "The customer struggled to complete a purchase because of the page layout, which affects usability but isn't urgent."
            ),
            example(
                    "It would be great if the dashboard supported dark mode.",
                    "FEATURE REQUEST", "NEUTRAL", "LOW", "Dark mode request",
                    "The customer is suggesting a new feature rather than reporting a problem, so there's no urgency."
            ),
            example(
                    "Your support agent was incredibly rude and unhelpful on the call today.",
                    "CUSTOMER SUPPORT", "NEGATIVE", "MEDIUM", "Poor support experience",
                    "The customer had a bad interaction with a support agent, which should be looked into but isn't a system-down emergency."
            ),
            example(
                    "Just wanted to say thanks, your support team resolved my issue super fast!",
                    "CUSTOMER SUPPORT", "POSITIVE", "LOW", "Fast support resolution",
                    "The customer is happy with how quickly support helped them, which is positive feedback with no action needed."
            ),
            example(
                    "Can you tell me what plans are available for a team of 10 people?",
                    "GENERAL INQUIRY", "NEUTRAL", "LOW", "Team plan pricing question",
                    "The customer is simply asking for information and has not reported a problem, so there is no urgency."
            ),
            example(
                    "How do I export my data to a CSV file?",
                    "GENERAL INQUIRY", "NEUTRAL", "LOW", "Data export question",
                    "The customer is asking how to do something rather than reporting a problem, so there is no urgency."
            ),
            example(
                    "asdkjaskjd fkjshdfk",
                    "OTHER", "NEUTRAL", "LOW", "Unclear message",
                    "The message doesn't contain any understandable content, so it can't be classified into a specific category."
            )
    );
}
