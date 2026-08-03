package com.example.feedbackAnalysis.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.feedbackAnalysis.exception.InvalidCsvException;

import lombok.extern.slf4j.Slf4j;

/**
 * Checks an uploaded file is usable BEFORE we try to actually read
 * its rows (see CsvReaderService) - is it present, is it a .csv file,
 * and does it have the "message" column we need.
 */
@Slf4j
@Service
public class CsvValidationService {

    /**
     * Throws an InvalidCsvException with a clear reason if the file
     * is missing, isn't a .csv file, has no header row, or is missing
     * the required "message" column. Does nothing if the file looks
     * usable.
     */
    public void validateFile(MultipartFile file){
        if(file==null || file.isEmpty()){
            log.warn("CSV upload rejected: file is empty");
            throw new InvalidCsvException("file is empty");
        }
        String type=file.getOriginalFilename();
        if(type==null || !type.toLowerCase().endsWith(".csv")){
            log.warn("CSV upload rejected: invalid file type ({})", type);
            throw new InvalidCsvException("Invalid file type");
        }
        try(
            InputStream inputStream=file.getInputStream();
            InputStreamReader inputStreamReader=new InputStreamReader(inputStream);
            BufferedReader br=new BufferedReader(inputStreamReader);

        ){
            String header=br.readLine();
            if(header==null){
                log.warn("CSV upload rejected: header is absent");
                throw new InvalidCsvException("header is absent");
            }
            String[] columnStrings=header.split(",");
            List<String> head=new ArrayList<>();
            for(String col:columnStrings){
                col=col.trim().toLowerCase();
                head.add(col);
            }
            if(!head.contains("message")){
                log.warn("CSV upload rejected: 'message' column is missing");
                throw new InvalidCsvException("column is missing");
            }
        }catch(IOException e){
            log.error("I/O error while reading uploaded CSV file", e);
            throw new InvalidCsvException("I/O error");
        }

        log.info("CSV file '{}' passed validation", type);
    }


}
