package com.example.feedbackAnalysis.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.dto.DashboardResponse;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;
import com.example.feedbackAnalysis.repository.FeedbackAnalysisRepository;

/**
 * Handles everything to do with ALREADY-ANALYSED feedback: saving a
 * new analysis result, building the dashboard numbers, finding
 * recurring themes, and paging through the results table.
 */
@Service
public class FeedbackAnalysisService {
    private final FeedbackAnalysisRepository feedbackAnalysisRepository;

    public FeedbackAnalysisService(FeedbackAnalysisRepository feedbackAnalysisRepository){
        this.feedbackAnalysisRepository=feedbackAnalysisRepository;
    }

    /**
     * Saves one AI analysis result (category/sentiment/urgency/theme/
     * reasoning) linked to a Feedback row.
     */
    public FeedbackAnalysis saveFeedbackAnalysis(FeedbackAnalysis feedbackAnalysis){
        return feedbackAnalysisRepository.save(feedbackAnalysis);
    }

    /**
     * "Processed feedback" simply means: feedback that already has an
     * AI analysis attached to it. Every row in this table IS a
     * processed feedback, so we just return all of them.
     */
    public List<FeedbackAnalysis> getAllProcessedFeedback(){
        return feedbackAnalysisRepository.findAll();
    }

    /**
     * Finds every analysed feedback that was IMPORTED (uploaded or
     * submitted) between {@code from} and {@code to} (both inclusive).
     * {@code from} and {@code to} only have a day (like 2026-08-01),
     * so we turn them into a full start-of-day and end-of-day moment
     * before searching.
     */
    public List<FeedbackAnalysis> getFeedbackBetweenDates(LocalDate from, LocalDate to){
        LocalDateTime start = from.atStartOfDay();               // e.g. 2026-08-01 00:00:00
        LocalDateTime end = LocalDateTime.of(to, LocalTime.MAX);  // e.g. 2026-08-05 23:59:59.999

        return feedbackAnalysisRepository.findByImportedAtBetween(start, end);
    }

    /**
     * Builds the numbers the dashboard needs: how many feedback items
     * fall into each sentiment / category / urgency, for the selected
     * date range.
     */
    public DashboardResponse getDashboard(LocalDate from, LocalDate to){
        List<FeedbackAnalysis> analyses = getFeedbackBetweenDates(from, to);

        // We start each map with EVERY possible value already set to 0,
        // in a fixed order (Positive, Neutral, Negative / High, Medium,
        // Low / etc). LinkedHashMap remembers that order. This means:
        //   1) the pie chart slices and the legend text always line up
        //      in the same order every time, and
        //   2) a value with 0 feedback still shows up (as 0) instead of
        //      disappearing from the chart entirely.
        Map<String, Integer> sentimentCounts = new LinkedHashMap<>();
        for (Sentiment sentiment : Sentiment.values()) {
            sentimentCounts.put(sentiment.toString(), 0);
        }

        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            categoryCounts.put(category.getDisplayName(), 0);
        }

        Map<String, Integer> urgencyCounts = new LinkedHashMap<>();
        for (Urgency urgency : Urgency.values()) {
            urgencyCounts.put(urgency.toString(), 0);
        }

        for (FeedbackAnalysis analysis : analyses) {
            String sentiment = analysis.getSentiment().toString();
            String category = analysis.getCategory().getDisplayName();
            String urgency = analysis.getUrgency().toString();

            sentimentCounts.put(sentiment, sentimentCounts.get(sentiment) + 1);
            categoryCounts.put(category, categoryCounts.get(category) + 1);
            urgencyCounts.put(urgency, urgencyCounts.get(urgency) + 1);
        }

        DashboardResponse dashboard = new DashboardResponse();
        dashboard.setTotalFeedbacks(analyses.size());
        dashboard.setSentimentCounts(sentimentCounts);
        dashboard.setCategoryCounts(categoryCounts);
        dashboard.setUrgencyCounts(urgencyCounts);

        return dashboard;
    }

    /**
     * Finds the themes that keep coming up across many feedback items,
     * instead of just listing every theme once per item.
     *
     * <p>The AI gives each piece of feedback its own short theme
     * phrase (e.g. "Login failure"). Two people might report the
     * exact same problem, and as long as the AI wrote the theme the
     * exact same way (ignoring lower/upper case), we count them as
     * the same recurring theme here. This is a simple, exact-text
     * match - it won't notice that "Login failure" and "Can't log in"
     * are really the same issue, but it's easy to understand and
     * works well when the AI is consistent about how it phrases a
     * theme.
     *
     * @param analyses the analysed feedback to scan
     * @param limit the maximum number of themes to return, biggest first
     */
    public List<Map.Entry<String, Integer>> getTopThemes(List<FeedbackAnalysis> analyses, int limit) {
        Map<String, Integer> themeCounts = new HashMap<>();

        // Remembers how the theme was ORIGINALLY written the first
        // time we saw it (e.g. "Login Issue"), so the final list still
        // reads like a normal sentence instead of all-lowercase.
        Map<String, String> originalSpelling = new HashMap<>();

        for (FeedbackAnalysis analysis : analyses) {
            String theme = analysis.getTheme();
            if (theme == null || theme.trim().isEmpty()) {
                continue;
            }

            String trimmedTheme = theme.trim();

            // Normalize case so "Login Issue" and "login issue" count
            // as the same theme.
            String key = trimmedTheme.toLowerCase();
            themeCounts.put(key, themeCounts.getOrDefault(key, 0) + 1);
            originalSpelling.putIfAbsent(key, trimmedTheme);
        }

        // Copy the counts into a plain list so we can sort it by count,
        // biggest first, using the original spelling as the label.
        List<Map.Entry<String, Integer>> sortedThemes = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : themeCounts.entrySet()) {
            String label = originalSpelling.get(entry.getKey());
            sortedThemes.add(Map.entry(label, entry.getValue()));
        }
        sortedThemes.sort(Comparator.comparing(Map.Entry<String, Integer>::getValue).reversed());

        if (sortedThemes.size() > limit) {
            sortedThemes = sortedThemes.subList(0, limit);
        }

        return sortedThemes;
    }

    /**
     * Gets one "page" of the most recently analysed feedback.
     *
     * @param page 0 for the first page, 1 for the second page, etc.
     * @param size how many rows to show per page (e.g. 10 or 20)
     */
    public Page<FeedbackAnalysis> getRecentAnalysedFeedback(int page, int size){
        Pageable pageable = PageRequest.of(page, size);
        return feedbackAnalysisRepository.findAllByOrderByIdDesc(pageable);
    }
}
