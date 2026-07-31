package com.example.feedbackAnalysis.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.service.FeedbackProcessingService;
import com.example.feedbackAnalysis.service.FeedbackService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RequestParam;



@RestController
@RequestMapping("/feedback")
public class FeedbackController {
    private FeedbackProcessingService feedbackProcessingService;
    private FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService, FeedbackProcessingService feedbackProcessingService){
        this.feedbackService=feedbackService;
        this.feedbackProcessingService=feedbackProcessingService;
    }

    @PostMapping
    public Feedback saveFeedback(@Valid @RequestBody Feedback feedback) {
        return feedbackService.saveFeedback(feedback);
    }

    @GetMapping
    public List<Feedback> getAllFeedback() {
        return feedbackService.getAllFeedback();
    }
    
    @PostMapping("/process")
    public String processFeedback() {
        feedbackProcessingService.processBatch();
        return "Feedback processing completed";
    }

}
