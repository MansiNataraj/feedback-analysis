package com.example.feedbackAnalysis.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.dto.DashboardResponse;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.repository.FeedbackAnalysisRepository;

@Service
public class FeedbackAnalysisService {
    private FeedbackAnalysisRepository feedbackAnalysisRepository;

    public FeedbackAnalysisService(FeedbackAnalysisRepository feedbackAnalysisRepository){
        this.feedbackAnalysisRepository=feedbackAnalysisRepository;
    }

    public FeedbackAnalysis saveFeedbackAnalysis(FeedbackAnalysis feedbackAnalysis){
        return feedbackAnalysisRepository.save(feedbackAnalysis);
    }

    // "Processed feedback" simply means: feedback that already has an
    // AI analysis attached to it. Every row in this table IS a processed
    // feedback, so we just return all of them.
    public List<FeedbackAnalysis> getAllProcessedFeedback(){
        return feedbackAnalysisRepository.findAll();
    }

    // Finds every analysed feedback whose ORIGINAL feedback date falls
    // between "from" and "to" (both inclusive).
    // "from" and "to" only have a day (like 2026-08-01), so we turn them
    // into a full start-of-day and end-of-day moment before searching.
    public List<FeedbackAnalysis> getFeedbackBetweenDates(LocalDate from, LocalDate to){
        LocalDateTime start = from.atStartOfDay();               // e.g. 2026-08-01 00:00:00
        LocalDateTime end = LocalDateTime.of(to, LocalTime.MAX);  // e.g. 2026-08-05 23:59:59.999

        return feedbackAnalysisRepository.findByFeedbackDateBetween(start, end);
    }

    // Builds the numbers the dashboard needs: how many feedback items
    // fall into each sentiment / category / urgency, for the selected
    // date range.
    public DashboardResponse getDashboard(LocalDate from, LocalDate to){
        List<FeedbackAnalysis> analyses = getFeedbackBetweenDates(from, to);

        Map<String, Integer> sentimentCounts = new HashMap<>();
        Map<String, Integer> categoryCounts = new HashMap<>();
        Map<String, Integer> urgencyCounts = new HashMap<>();

        for (FeedbackAnalysis analysis : analyses) {
            String sentiment = analysis.getSentiment().toString();
            String category = analysis.getCategory().toString();
            String urgency = analysis.getUrgency().toString();

            // getOrDefault(key, 0) means: "give me the current count for
            // this key, or 0 if it isn't in the map yet" - then we add 1.
            sentimentCounts.put(sentiment, sentimentCounts.getOrDefault(sentiment, 0) + 1);
            categoryCounts.put(category, categoryCounts.getOrDefault(category, 0) + 1);
            urgencyCounts.put(urgency, urgencyCounts.getOrDefault(urgency, 0) + 1);
        }

        DashboardResponse dashboard = new DashboardResponse();
        dashboard.setTotalFeedbacks(analyses.size());
        dashboard.setSentimentCounts(sentimentCounts);
        dashboard.setCategoryCounts(categoryCounts);
        dashboard.setUrgencyCounts(urgencyCounts);

        return dashboard;
    }
}
