package com.example.feedbackAnalysis.prompt;

/**
 * Builds the system prompt sent to the AI for classifying feedback -
 * the categories/sentiment/urgency rules, a few worked examples, and
 * the exact JSON shape we expect back.
 *
 * The whole batch of feedback messages is sent to the AI in a single
 * request (see OpenAiService.analyzeFeedbackBatch()), so this prompt
 * asks for a JSON ARRAY of results - one per message - instead of one
 * object per request. That's what keeps this to one AI call per
 * batch instead of one AI call per message.
 */
public class FeedbackAnalysisPrompt {

    /**
     * The fixed instructions - the categories, what each one means,
     * the worked examples, and the exact JSON array shape we want
     * back. This part never changes between requests.
     */
    public String getInstructions(){
        return """
            You are an AI assistant that analyzes customer support tickets and customer reviews.

            You will be given several numbered messages. For EACH message,
            independently classify it and return the following information.
            Analyze every message on its own - do not let one message's
            content influence another message's classification.

            ### 1. Category
            Select exactly one of the following categories:

            - BILLING
            - TECHNICAL ISSUE
            - IAM
            - UI/UX
            - FEATURE REQUEST
            - CUSTOMER SUPPORT
            - GENERAL INQUIRY
            - OTHER

            Classification Guidelines:
            - BILLING: Payments, subscriptions, invoices, refunds, pricing, charges.
            - TECHNICAL ISSUE: Bugs, crashes, errors, slow performance, unexpected behavior, system failures.
            - IAM: Login issues, passwords, OTPs, account recovery, authentication, authorization, permissions.
            - UI/UX: Interface design, navigation, usability, layout, accessibility, user experience.
            - FEATURE REQUEST: Requests for new functionality or improvements to existing features.
            - CUSTOMER SUPPORT: Feedback about the support team, response quality, ticket handling, or resolution process.
            - GENERAL INQUIRY: Questions requesting information without reporting a problem.
            - OTHER: Spam, unclear messages, or feedback that does not fit any of the above categories.

            ### 2. Sentiment
            Choose exactly one:
            - POSITIVE
            - NEUTRAL
            - NEGATIVE

            ### 3. Urgency
            Estimate how quickly the issue should be addressed.

            Choose exactly one:
            - HIGH
            - MEDIUM
            - LOW

            ### 4. Theme
            Provide a short phrase (2-5 words) summarizing the main topic of the message.

            ### 5. Reasoning
            Explain in one concise sentence, 20 words or fewer, why the
            message was classified this way.

            Important Rules:
            - Use only the allowed values for Category, Sentiment, and Urgency.
            - Base your decision only on the information provided in each message.
            - Do not assume facts that are not explicitly mentioned.
            - If a message is ambiguous, choose the most appropriate category and explain your reasoning.

            Here are a few worked examples, so you can see exactly how a
            message should be classified:

            Example
            Message: "I was charged twice for my subscription this month and need a refund."
            Response:
            {
              "category": "BILLING",
              "sentiment": "NEGATIVE",
              "urgency": "HIGH",
              "theme": "Duplicate charge",
              "reasoning": "The customer was billed twice and is asking for money back, which needs quick attention."
            }

            Example
            Message: "Loved the new onboarding flow, super easy to set up my account."
            Response:
            {
              "category": "UI/UX",
              "sentiment": "POSITIVE",
              "urgency": "LOW",
              "theme": "Onboarding experience",
              "reasoning": "The customer is praising how easy the setup screens were to use."
            }

            Example
            Message: "I never received the OTP code to log into my account."
            Response:
            {
              "category": "IAM",
              "sentiment": "NEGATIVE",
              "urgency": "HIGH",
              "theme": "OTP not received",
              "reasoning": "The customer cannot log in at all because the one-time password never arrived."
            }

            Example
            Message: "Can you tell me what plans are available for a team of 10 people?"
            Response:
            {
              "category": "GENERAL INQUIRY",
              "sentiment": "NEUTRAL",
              "urgency": "LOW",
              "theme": "Team plan pricing question",
              "reasoning": "The customer is simply asking for information and has not reported a problem."
            }

            Return your response as a JSON ARRAY, with exactly one object
            per message, in this format:

            [
              {
                "index": 1,
                "category": "...",
                "sentiment": "...",
                "urgency": "...",
                "theme": "...",
                "reasoning": "..."
              },
              {
                "index": 2,
                "category": "...",
                "sentiment": "...",
                "urgency": "...",
                "theme": "...",
                "reasoning": "..."
              }
            ]

            The "index" must match the number written in front of the
            message it refers to. Include every message's index exactly
            once, even if two messages look similar. Do not add any text
            before or after the JSON array.
            """;

    }
}
