package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.repository.FeedbackRepository;

/**
 * Handles saving and reading raw Feedback rows (before any AI
 * analysis has happened) - this is the table CSV uploads write into,
 * and that FeedbackProcessingService reads from to run analysis.
 */
@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;

    public FeedbackService(FeedbackRepository feedbackRepository){
        this.feedbackRepository=feedbackRepository;
    }

    /** Saves a single feedback message. */
    public Feedback saveFeedback(Feedback feedback){
            return feedbackRepository.save(feedback);
    }

    /** Saves many feedback messages at once (used by the CSV upload flow). */
    public List<Feedback> saveFeedbacks(List<Feedback> feedbacks){
        return feedbackRepository.saveAll(feedbacks);
    }

    /** Returns every feedback row, analysed or not. */
    public List<Feedback> getAllFeedback(){
        return feedbackRepository.findAll();
    }

    /** Returns every feedback row that hasn't been analysed by the AI yet. */
    public List<Feedback> getUnprocessedFeedbacks(){
        return feedbackRepository.getUnprocessedFeedbacks();
    }
}
