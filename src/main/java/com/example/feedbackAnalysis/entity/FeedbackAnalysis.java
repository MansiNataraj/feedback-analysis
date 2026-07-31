package com.example.feedbackAnalysis.entity;

import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Entity
@Table(name="feedback_analysis")
@Data
public class FeedbackAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long feedbackId;

    @NotBlank
    private String category;

    @NotNull
    private Sentiment sentiment;

    @NotNull
    private Urgency urgency;

    @NotBlank
    private String theme;

    @NotBlank
    private String reasoning;
    
}
