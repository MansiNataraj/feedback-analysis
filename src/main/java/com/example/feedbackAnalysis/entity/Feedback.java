package com.example.feedbackAnalysis.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * One raw piece of customer feedback - typed in by hand, or one row
 * from an uploaded CSV - before any AI analysis has happened. Once
 * this has been analysed, a matching FeedbackAnalysis row is created
 * and linked back to this one.
 */
@Entity
@Table(name="feedback")
@Data
public class Feedback {

    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message="Message cannot be blank")
    @Column(nullable = false, length = 2000)
    private String message;
    
    /**
     * The date and time when the customer originally submitted the feedback.
     * This value comes from the CSV file.
     */
    private LocalDateTime feedbackDate;

    /**
     * The date and time when our application imported the feedback
     * into the database.
     */
    private LocalDateTime importedAt;

    @PrePersist
    public void setImportedAt() {
        importedAt = LocalDateTime.now();
    }
    
}
