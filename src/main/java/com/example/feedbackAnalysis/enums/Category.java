package com.example.feedbackAnalysis.enums;

/**
 * The fixed list of categories the AI is allowed to classify feedback
 * into (see FeedbackAnalysisPrompt for the full description of each).
 */
public enum Category {
    BILLING("Billing"),
    TECHNICAL_ISSUE("Technical Issue"),
    IAM("Login & Account (IAM)"),
    UI_UX("UI/UX"),
    FEATURE_REQUEST("Feature Request"),
    CUSTOMER_SUPPORT("Customer Support"),
    GENERAL_INQUIRY("General Inquiry"),
    OTHER("Other");

    // The friendly text we show on screen (e.g. in the dashboard),
    // instead of the raw enum name like "TECHNICAL_ISSUE".
    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    /** The friendly, human-readable name shown on screen (e.g. "Technical Issue"). */
    public String getDisplayName() {
        return displayName;
    }
}
