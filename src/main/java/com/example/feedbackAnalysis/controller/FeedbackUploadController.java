package com.example.feedbackAnalysis.controller;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.exception.InvalidCsvException;
import com.example.feedbackAnalysis.service.CsvReaderService;
import com.example.feedbackAnalysis.service.CsvValidationService;
import com.example.feedbackAnalysis.service.FeedbackService;

/**
 * A plain REST version of the CSV upload feature (for testing with
 * Postman, etc.) - the normal way to upload a CSV is the "Upload CSV"
 * button on the /submit page, which uses WebController instead.
 */
@RestController
@RequestMapping("/feedback/upload")
public class FeedbackUploadController {

    private final FeedbackService feedbackService;
    private final CsvValidationService csvValidationService;
    private final CsvReaderService csvReaderService;

    public FeedbackUploadController(FeedbackService feedbackService, CsvReaderService csvReaderService, CsvValidationService csvValidationService) {
        this.feedbackService = feedbackService;
        this.csvReaderService = csvReaderService;
        this.csvValidationService = csvValidationService;
    }

    /**
     * POST /feedback/upload with a "file" form field containing a CSV.
     * Returns a plain text message: how many rows were saved, or what
     * went wrong with the file.
     */
    @PostMapping
    public String uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            csvValidationService.validateFile(file);
            List<Feedback> feedbacks = csvReaderService.csvReader(file);
            feedbackService.saveFeedbacks(feedbacks);
            return feedbacks.size() + " entries uploaded";
        } catch (InvalidCsvException e) {
            return e.getMessage();
        }
    }

}
