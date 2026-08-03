package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;



@Service
public class FeedbackProcessingService {

    private FeedbackService feedbackService;
    private FeedbackAnalysisService feedbackAnalysisService;
    private OpenAiService openAiService;

    public FeedbackProcessingService(FeedbackAnalysisService feedbackAnalysisService,FeedbackService feedbackService,OpenAiService openAiService){
        this.feedbackAnalysisService=feedbackAnalysisService;
        this.feedbackService=feedbackService;
        this.openAiService=openAiService;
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
            FeedbackAnalysis analysis=openAiService.analyzeFeedback(feedback);
            analysis.setFeedback(feedback);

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
