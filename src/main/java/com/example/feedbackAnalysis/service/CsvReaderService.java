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

@Service
public class CsvReaderService {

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
                    throw new InvalidCsvException("Row "+ record.getRecordNumber()+": message is empty");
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
            throw new InvalidCsvException("I/O error");
        }

        return feedbacks;
    }
}