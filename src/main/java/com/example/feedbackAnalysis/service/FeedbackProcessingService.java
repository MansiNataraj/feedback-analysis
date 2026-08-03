package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;

import lombok.extern.slf4j.Slf4j;

@Slf4j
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
        log.info("Starting batch processing of unprocessed feedback (batch size: {})", batchSize);

        int totalProcessed = 0;
        List<Feedback> process=createBatch();
        while(!process.isEmpty()){
            processSingleBatch(process);
            totalProcessed += process.size();
            process=createBatch();
        }

        log.info("Finished batch processing. Total feedback analysed: {}", totalProcessed);
    }

    public void processSingleBatch(List<Feedback> process){
        for(Feedback feedback:process){
            FeedbackAnalysis analysis=openAiService.analyzeFeedback(feedback);
            analysis.setFeedback(feedback);

            feedbackAnalysisService.saveFeedbackAnalysis(analysis);
        }
    }


    @Value("${feedback.processing.batch-size:10}")
    private int batchSize;

    public List<Feedback> createBatch(){
        List<Feedback> feedbacks=feedbackService.getUnprocessedFeedbacks();
        List<Feedback> batch;
        if(batchSize>feedbacks.size()){
            batch=feedbacks;
        }else{
            batch=feedbacks.subList(0,batchSize);
        }
        return batch;
    } 
}
