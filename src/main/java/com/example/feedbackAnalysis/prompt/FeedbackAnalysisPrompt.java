package com.example.feedbackAnalysis.prompt;

public class FeedbackAnalysisPrompt {
    public String getPrompt(){
        return """
            You are an AI assistant that analyzes customer support tickets and customer reviews.

            Your task is to classify the given message and return the following information.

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
            Explain in one concise sentence why the message was classified this way.

            Important Rules:
            - Use only the allowed values for Category, Sentiment, and Urgency.
            - Base your decision only on the information provided in the message.
            - Do not assume facts that are not explicitly mentioned.
            - If the message is ambiguous, choose the most appropriate category and explain your reasoning.

            Return your response in the following JSON format:

            {
              "category": "...",
              "sentiment": "...",
              "urgency": "...",
              "theme": "...",
              "reasoning": "..."
            }

            Here are a few worked examples, so you can see exactly how a
            message should be classified:

            Example 1
            Message: "I was charged twice for my subscription this month and need a refund."
            Response:
            {
              "category": "BILLING",
              "sentiment": "NEGATIVE",
              "urgency": "HIGH",
              "theme": "Duplicate charge",
              "reasoning": "The customer was billed twice and is asking for money back, which is a billing problem that needs quick attention."
            }

            Example 2
            Message: "Loved the new onboarding flow, super easy to set up my account."
            Response:
            {
              "category": "UI/UX",
              "sentiment": "POSITIVE",
              "urgency": "LOW",
              "theme": "Onboarding experience",
              "reasoning": "The customer is praising how easy the setup screens were to use, which is positive feedback about the interface."
            }

            Example 3
            Message: "Can you tell me what plans are available for a team of 10 people?"
            Response:
            {
              "category": "GENERAL_INQUIRY",
              "sentiment": "NEUTRAL",
              "urgency": "LOW",
              "theme": "Team plan pricing question",
              "reasoning": "The customer is simply asking for information and has not reported a problem, so there is no urgency."
            }
            """;

    }
}
