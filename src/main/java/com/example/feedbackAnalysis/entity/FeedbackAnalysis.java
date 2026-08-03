package com.example.feedbackAnalysis.entity;

import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.enums.Sentiment;
import com.example.feedbackAnalysis.enums.Urgency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * The AI's classification of one Feedback row: which category it
 * belongs to, its sentiment, how urgent it is, a short theme, and a
 * one-line reasoning for the decision. Linked one-to-one back to the
 * Feedback row it was generated from.
 */
@Entity
@Table(name="feedback_analysis")
@Data
public class FeedbackAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "feedback_id")
    private Feedback feedback;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Category category;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Sentiment sentiment;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Urgency urgency;

    @NotBlank
    @Column(length = 500)
    private String theme;

    // The AI's one-line explanation of why it chose this
    // category/sentiment/urgency. It's supposed to be short, but the
    // model doesn't always stick to that, so we give it plenty of
    // room instead of risking a database error on every analysis run.
    @NotBlank
    @Column(length = 1000)
    private String reasoning;
    
}
