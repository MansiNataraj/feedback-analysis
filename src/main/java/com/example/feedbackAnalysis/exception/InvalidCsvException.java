package com.example.feedbackAnalysis.exception;

/**
 * Thrown whenever an uploaded CSV file is unusable - missing, wrong
 * file type, missing the required "message" column, or containing a
 * row that fails validation (blank message, message too long, or an
 * invalid date). The message on this exception is written to be
 * shown directly to the user, since it explains exactly what's wrong
 * with their file.
 */
public class InvalidCsvException extends RuntimeException {

    public InvalidCsvException(String message) {
        super(message);
    }
}
