package com.example.feedbackAnalysis.service;

import org.springframework.stereotype.Service;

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
    
}
