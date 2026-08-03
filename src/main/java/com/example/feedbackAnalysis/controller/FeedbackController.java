package com.example.feedbackAnalysis.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.feedbackAnalysis.dto.DashboardResponse;
import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.exception.AiServiceException;
import com.example.feedbackAnalysis.service.FeedbackAnalysisService;
import com.example.feedbackAnalysis.service.FeedbackProcessingService;
import com.example.feedbackAnalysis.service.FeedbackService;
import com.example.feedbackAnalysis.service.OpenAiService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;



/**
 * Plain REST/JSON endpoints for the feedback pipeline (handy for
 * testing with Postman) - saving feedback, running analysis, and
 * reading back the results and dashboard numbers as JSON. The normal
 * Thymeleaf pages (submit/analytics) use WebController instead.
 */
@RestController
@RequestMapping("/feedback")
public class FeedbackController {
    private FeedbackProcessingService feedbackProcessingService;
    private FeedbackService feedbackService;
    private FeedbackAnalysisService feedbackAnalysisService;
    private OpenAiService openAiService;

    public FeedbackController(FeedbackService feedbackService, FeedbackProcessingService feedbackProcessingService,FeedbackAnalysisService feedbackAnalysisService,OpenAiService openAiService){
        this.feedbackService=feedbackService;
        this.feedbackProcessingService=feedbackProcessingService;
        this.feedbackAnalysisService=feedbackAnalysisService;
        this.openAiService=openAiService;
    }

    /** POST /feedback - saves one feedback item from a JSON body like {"message": "..."}. */
    @PostMapping
    public Feedback saveFeedback(@Valid @RequestBody Feedback feedback) {
        return feedbackService.saveFeedback(feedback);
    }

    /** GET /feedback - lists every feedback item, analysed or not. */
    @GetMapping
    public List<Feedback> getAllFeedback() {
        return feedbackService.getAllFeedback();
    }

    /** POST /feedback/process - runs AI analysis on every unprocessed feedback item. */
    @PostMapping("/process")
    public String processFeedback() {
        try {
            feedbackProcessingService.processBatch();
            return "Feedback processing completed";
        } catch (AiServiceException e) {
            return "Feedback processing failed: " + e.getMessage();
        }
    }

    /** POST /feedback/call - a quick manual test that just asks the AI a fixed question. */
    @PostMapping("/call")
    public String getResponse() {
        try {
            return openAiService.getResponse("what is sentiment analysis, explain in one sentence");
        } catch (AiServiceException e) {
            return e.getMessage();
        }
    }

    /**
     * Get every feedback that has already been analysed by the AI.
     * Try it at: GET http://localhost:8080/feedback/analysis
     */
    @GetMapping("/analysis")
    public List<FeedbackAnalysis> getAllProcessedFeedback() {
        return feedbackAnalysisService.getAllProcessedFeedback();
    }

    /**
     * Get the dashboard numbers for a chosen date range. "from" and
     * "to" must be in yyyy-MM-dd format.
     * Try it at: GET http://localhost:8080/feedback/dashboard?from=2026-07-28&to=2026-08-02
     */
    @GetMapping("/dashboard")
    public DashboardResponse getDashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return feedbackAnalysisService.getDashboard(from, to);
    }

    /**
     * Get a plain-text summary paragraph for a chosen date range.
     * Try it at: GET http://localhost:8080/feedback/summary?from=2026-07-28&to=2026-08-02
     */
    @GetMapping("/summary")
    public String getSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        List<FeedbackAnalysis> analyses = feedbackAnalysisService.getFeedbackBetweenDates(from, to);
        try {
            return openAiService.generateSummary(analyses);
        } catch (AiServiceException e) {
            return e.getMessage();
        }
    }

}
