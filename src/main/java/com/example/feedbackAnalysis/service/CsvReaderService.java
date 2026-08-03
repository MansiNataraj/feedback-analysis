package com.example.feedbackAnalysis.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.exception.InvalidCsvException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class CsvReaderService {

    // Keep this the same as WebController.MAX_MESSAGE_LENGTH, so a row
    // in a CSV file follows the same rule as typing a message by hand.
    private static final int MAX_MESSAGE_LENGTH = 2000;

    public List<Feedback> csvReader(MultipartFile file) {

        List<Feedback> feedbacks = new ArrayList<>();

        try(
            BufferedReader br = new BufferedReader(
                new InputStreamReader(file.getInputStream())
            );

            CSVParser csvParser = CSVFormat.DEFAULT
                    .builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(br);
        ){

            for(CSVRecord record : csvParser){

                String message = record.get("message");

                if(message==null||message.trim().isEmpty()){
                    log.warn("CSV row {} rejected: message is empty", record.getRecordNumber());
                    throw new InvalidCsvException("Row "+ record.getRecordNumber()+": message is empty");
                }

                if(message.trim().length() > MAX_MESSAGE_LENGTH){
                    log.warn("CSV row {} rejected: message too long ({} characters)", record.getRecordNumber(), message.trim().length());
                    throw new InvalidCsvException("Row "+ record.getRecordNumber()+": message is too long (max "+MAX_MESSAGE_LENGTH+" characters)");
                }

                LocalDateTime feedbackDate = null;

                if(record.isMapped("date") && !record.get("date").trim().isEmpty()){
                    feedbackDate = LocalDateTime.parse(record.get("date").trim());
                }

                Feedback feedback = new Feedback();
                feedback.setMessage(message);
                feedback.setFeedbackDate(feedbackDate);

                feedbacks.add(feedback);
            }

        }catch(IOException e){
            log.error("I/O error while parsing uploaded CSV file", e);
            throw new InvalidCsvException("I/O error");
        }

        log.info("Read {} feedback rows from uploaded CSV file", feedbacks.size());
        return feedbacks;
    }
}