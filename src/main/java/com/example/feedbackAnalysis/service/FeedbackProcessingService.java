package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;



@Service
public class FeedbackProcessingService {

    private FeedbackService feedbackService;
    private FeedbackAnalysisService feedbackAnalysisService;

    public FeedbackProcessingService(FeedbackAnalysisService feedbackAnalysisService,FeedbackService feedbackService){
        this.feedbackAnalysisService=feedbackAnalysisService;
        this.feedbackService=feedbackService;
    }

    public void processBatch(){
        List<Feedback> process=createBatch();
        while(!process.isEmpty()){
            processSingleBatch(process);
            process=createBatch();
        }

    }

    public void processSingleBatch(List<Feedback> process){
        for(Feedback feedback:process){
            FeedbackAnalysis analysis=new FeedbackAnalysis();
            analysis.setFeedbackId(feedback.getId());
            analysis.setCategory("Other");
            analysis.setSentiment(Sentiment.NEUTRAL);
            analysis.setUrgency(Urgency.MEDIUM);
            analysis.setTheme("Dummy theme");
            analysis.setReasoning("Dummy reasoning for testing");

            feedbackAnalysisService.saveFeedbackAnalysis(analysis);
        }
    }


    @Value("${feedback.processing.batch-size:3}")
    private int batchSize;

    public List<Feedback> createBatch(){
        List<Feedback> feedbacks=feedbackService.getUnproccesedFeedbacks();
        List<Feedback> batch;
        if(batchSize>feedbacks.size()){
            batch=feedbacks;
        }else{
            batch=feedbacks.subList(0,batchSize);
        }
        return batch;
    } 
}
