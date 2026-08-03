package com.example.feedbackAnalysis.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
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

/**
 * Reads an already-validated CSV file (see CsvValidationService) and
 * turns each row into a Feedback object, ready to be saved. Uses the
 * Apache Commons CSV library to do the actual parsing.
 */
@Slf4j
@Service
public class CsvReaderService {

    // Keep this the same as WebController.MAX_MESSAGE_LENGTH, so a row
    // in a CSV file follows the same rule as typing a message by hand.
    private static final int MAX_MESSAGE_LENGTH = 2000;

    /**
     * Parses every row of the CSV into a Feedback object.
     *
     * @throws InvalidCsvException if any row has a blank/too-long
     *         message, an invalid date, or the file can't be read at all
     */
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
                    // Some spreadsheet apps (e.g. Excel, Numbers) export
                    // the header exactly as typed, like "Message" with a
                    // capital M. Without this, record.get("message")
                    // below would only match a lowercase "message"
                    // column and fail on anything else.
                    .setIgnoreHeaderCase(true)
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
                    feedbackDate = parseFeedbackDate(record.get("date").trim(), record.getRecordNumber());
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

    /**
     * Accepts either a full date-and-time value (e.g.
     * "2026-06-28T10:00:00") or just a plain date (e.g. "2026-06-28",
     * which is what spreadsheet apps like Excel/Numbers usually
     * export dates as). A plain date is treated as midnight on that
     * day. Anything that isn't a valid date at all (e.g. a typo like
     * "2026-13-45") is reported as a clear row-by-row error instead of
     * crashing the whole upload.
     */
    private LocalDateTime parseFeedbackDate(String rawDate, long rowNumber) {
        try {
            return LocalDateTime.parse(rawDate);
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(rawDate).atStartOfDay();
            } catch (DateTimeParseException e2) {
                log.warn("CSV row {} rejected: invalid date '{}'", rowNumber, rawDate);
                throw new InvalidCsvException("Row " + rowNumber + ": '" + rawDate + "' is not a valid date");
            }
        }
    }
}