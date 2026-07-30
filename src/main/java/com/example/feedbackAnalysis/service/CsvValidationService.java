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

@Service
public class CsvValidationService {
    
    public void validateFile(MultipartFile file){
        if(file==null || file.isEmpty()){
            throw new InvalidCsvException("file is empty");
        }
        String type=file.getOriginalFilename();
        if(type==null || !type.toLowerCase().endsWith(".csv")){
            throw new InvalidCsvException("Invalid file type");
        }
        try(
            InputStream inputStream=file.getInputStream();
            InputStreamReader inputStreamReader=new InputStreamReader(inputStream);
            BufferedReader br=new BufferedReader(inputStreamReader);
            
        ){
            String header=br.readLine();
            if(header==null){
                throw new InvalidCsvException("header is absent");
            }
            String[] columnStrings=header.split(",");
            List<String> head=new ArrayList<>();
            for(String col:columnStrings){
                col=col.trim().toLowerCase();
                head.add(col);
            }
            if(!head.contains("message")){
                throw new InvalidCsvException("column is missing");
            }
        }catch(IOException e){
            throw new InvalidCsvException("I/O error");
        }
        
    }
    

}
