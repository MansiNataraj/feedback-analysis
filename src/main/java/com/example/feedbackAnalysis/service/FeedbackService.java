package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.repository.FeedbackRepository;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;

    public FeedbackService(FeedbackRepository feedbackRepository){
        this.feedbackRepository=feedbackRepository;
    }

    public Feedback saveFeedback(Feedback feedback){
            return feedbackRepository.save(feedback);
    }

    public List<Feedback> saveFeedbacks(List<Feedback> feedbacks){
        return feedbackRepository.saveAll(feedbacks);
    }

    public List<Feedback> getAllFeedback(){
        return feedbackRepository.findAll();
    }

    public List<Feedback> getUnproccesedFeedbacks(){
        return feedbackRepository.getUnprocessedFeedbacks();
    }
}
