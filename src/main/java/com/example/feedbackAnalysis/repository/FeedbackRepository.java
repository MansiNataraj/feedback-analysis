package com.example.feedbackAnalysis.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.feedbackAnalysis.entity.Feedback;

/**
 * Database access for the "feedback" table (JpaRepository already
 * gives us save()/findAll()/etc. for free - this interface just adds
 * the one custom query below).
 */
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    /**
     * Finds every Feedback row that does NOT yet have a matching
     * FeedbackAnalysis row - in other words, feedback that hasn't
     * been sent to the AI for classification yet.
     */
    @Query("""
        SELECT f FROM Feedback f
        WHERE NOT EXISTS(
            SELECT fa
            FROM FeedbackAnalysis fa
            WHERE fa.feedback.id = f.id
        )
        ORDER BY f.id
    """)
    List<Feedback> getUnprocessedFeedbacks();

}
