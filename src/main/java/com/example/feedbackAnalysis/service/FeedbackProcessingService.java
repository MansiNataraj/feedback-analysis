package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;

import lombok.extern.slf4j.Slf4j;

/**
 * Runs AI analysis on every unprocessed Feedback row, one small batch
 * at a time (see {@code batchSize} below) instead of all at once, so
 * a single "Start Analysis" click doesn't try to send hundreds of
 * requests to OpenAI in one go.
 */
@Slf4j
@Service
public class FeedbackProcessingService {

    private final FeedbackService feedbackService;
    private final FeedbackAnalysisService feedbackAnalysisService;
    private final OpenAiService openAiService;

    // How many feedback rows go into a single AI request at once - see
    // application.properties ("feedback.processing.batch-size"). If
    // that property isn't set, this defaults to 10.
    @Value("${feedback.processing.batch-size:10}")
    private int batchSize;

    public FeedbackProcessingService(FeedbackAnalysisService feedbackAnalysisService,FeedbackService feedbackService,OpenAiService openAiService){
        this.feedbackAnalysisService=feedbackAnalysisService;
        this.feedbackService=feedbackService;
        this.openAiService=openAiService;
    }

    /**
     * Keeps pulling and analysing batches of unprocessed feedback
     * until there's nothing left to process.
     */
    public void processBatch(){
        log.info("Starting batch processing of unprocessed feedback (batch size: {})", batchSize);

        int totalProcessed = 0;
        List<Feedback> batch=createBatch();
        while(!batch.isEmpty()){
            processSingleBatch(batch);
            totalProcessed += batch.size();
            batch=createBatch();
        }

        log.info("Finished batch processing. Total feedback analysed: {}", totalProcessed);
    }

    /**
     * Sends this ENTIRE batch to the AI in one request (see
     * OpenAiService.analyzeFeedbackBatch()) instead of one request per
     * feedback item, then saves each result.
     */
    public void processSingleBatch(List<Feedback> batch){
        List<FeedbackAnalysis> analyses = openAiService.analyzeFeedbackBatch(batch);

        for (int i = 0; i < batch.size(); i++) {
            FeedbackAnalysis analysis = analyses.get(i);
            analysis.setFeedback(batch.get(i));
            feedbackAnalysisService.saveFeedbackAnalysis(analysis);
        }
    }

    /**
     * Grabs up to {@code batchSize} unprocessed feedback rows. If
     * fewer than {@code batchSize} rows are actually waiting, this
     * just returns however many there are (not a fixed-size batch
     * every time).
     */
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
