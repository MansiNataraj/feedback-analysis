package com.example.feedbackAnalysis.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.feedbackAnalysis.dto.DashboardResponse;
import com.example.feedbackAnalysis.service.FeedbackAnalysisService;
import com.example.feedbackAnalysis.service.PieChartService;

/**
 * These endpoints each return a PNG picture of a pie chart (not JSON,
 * not HTML) - that's what lets us show a chart on the analytics page
 * using a plain <img> tag, with no JavaScript involved at all.
 */
@RestController
@RequestMapping("/feedback/chart")
public class ChartController {

    private final FeedbackAnalysisService feedbackAnalysisService;
    private final PieChartService pieChartService;

    public ChartController(FeedbackAnalysisService feedbackAnalysisService, PieChartService pieChartService) {
        this.feedbackAnalysisService = feedbackAnalysisService;
        this.pieChartService = pieChartService;
    }

    /** GET /feedback/chart/sentiment?from=...&to=... - the sentiment pie chart PNG. */
    @GetMapping(value = "/sentiment", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] sentimentChart(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) throws Exception {
        DashboardResponse dashboard = feedbackAnalysisService.getDashboard(from, to);
        return pieChartService.generateSentimentChart(dashboard.getSentimentCounts());
    }

    /** GET /feedback/chart/category?from=...&to=... - the category pie chart PNG. */
    @GetMapping(value = "/category", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] categoryChart(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) throws Exception {
        DashboardResponse dashboard = feedbackAnalysisService.getDashboard(from, to);
        return pieChartService.generateCategoryChart(dashboard.getCategoryCounts());
    }

    /** GET /feedback/chart/urgency?from=...&to=... - the urgency pie chart PNG. */
    @GetMapping(value = "/urgency", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] urgencyChart(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) throws Exception {
        DashboardResponse dashboard = feedbackAnalysisService.getDashboard(from, to);
        return pieChartService.generateUrgencyChart(dashboard.getUrgencyCounts());
    }
}
