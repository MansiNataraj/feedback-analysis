package com.example.feedbackAnalysis.dto;

import java.util.Map;

import lombok.Data;

/**
 * This is just a simple "container" object.
 * It doesn't get saved to the database - it only exists so we can
 * send a clean, organized response back to the frontend as JSON.
 */
@Data
public class DashboardResponse {

    // how many feedback items were found in the selected date range
    private int totalFeedbacks;

    // example: { "POSITIVE": 5, "NEGATIVE": 2, "NEUTRAL": 1 }
    private Map<String, Integer> sentimentCounts;

    // example: { "BILLING": 3, "TECHNICAL_ISSUE": 4 }
    private Map<String, Integer> categoryCounts;

    // example: { "HIGH": 2, "MEDIUM": 4, "LOW": 2 }
    private Map<String, Integer> urgencyCounts;
}
