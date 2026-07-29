package com.example.feedbackAnalysis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FeedbackAnalysisApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeedbackAnalysisApplication.class, args);
    }

}

/*package com.example.feedbackAnalysis;

import javax.sql.DataSource;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.sql.Connection;

@SpringBootApplication
public class FeedbackAnalysisApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeedbackAnalysisApplication.class, args);
    }

    @Bean
    CommandLineRunner checkUser(DataSource dataSource) {
        return args -> {
            try(Connection connection = dataSource.getConnection()) {
                var statement = connection.createStatement();
                var result = statement.executeQuery("SELECT current_user");

                if(result.next()) {
                    System.out.println("DATABASE USER: " + result.getString(1));
                }
            }
        };
    }
}*/