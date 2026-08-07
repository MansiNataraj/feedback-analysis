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
 * A single ticket typed in by a regular user (see /user/submit). This
 * is deliberately a completely separate table from "feedback" - it's
 * just a holding area ("inbox") for raw tickets that haven't been
 * looked at yet.
 *
 * Nothing in this table is ever analyzed by the AI directly. Instead,
 * the CX team exports everything here as a CSV (see
 * WebController.exportUnprocessedTickets()) and re-uploads that same CSV
 * through the normal "Upload CSV" flow, which is what actually saves
 * things into the "feedback" table for AI analysis. Once a batch of
 * tickets has been exported, it's deleted from this table so the
 * inbox doesn't keep showing the same tickets over and over.
 */
@Entity
@Table(name = "user_feedbacks")
@Data
public class UserFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Message cannot be blank")
    @Column(nullable = false, length = 2000)
    private String message;

    /**
     * The moment the user submitted this ticket. Always set
     * automatically to "now" - see setSubmittedAt() below - since a
     * user typing this in right now has no separate "date" to give us
     * (that's only a thing for CSV uploads).
     */
    private LocalDateTime submittedAt;

    @PrePersist
    public void setSubmittedAt() {
        submittedAt = LocalDateTime.now();
    }
}
