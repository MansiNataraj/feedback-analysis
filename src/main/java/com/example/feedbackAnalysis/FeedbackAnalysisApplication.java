package com.example.feedbackAnalysis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The entry point of the app. Running main() here starts up the whole
 * Spring Boot application - the embedded web server, the database
 * connection, and every @Service/@Controller/@Repository class get
 * created and wired together automatically, thanks to
 * @SpringBootApplication.
 */
@SpringBootApplication
public class FeedbackAnalysisApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeedbackAnalysisApplication.class, args);
    }

}