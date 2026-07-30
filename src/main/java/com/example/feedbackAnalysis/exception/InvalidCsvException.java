package com.example.feedbackAnalysis.exception;

public class InvalidCsvException extends RuntimeException{
    
    public InvalidCsvException(String message){
        super(message);
    }
}
