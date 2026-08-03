package com.example.feedbackAnalysis.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.feedbackAnalysis.entity.FeedbackAnalysis;

/**
 * Database access for the "feedback_analysis" table (JpaRepository
 * already gives us save()/findAll()/etc. for free).
 */
public interface FeedbackAnalysisRepository extends JpaRepository<FeedbackAnalysis, Long> {

    /**
     * Finds all analysed feedback where the ORIGINAL feedback date
     * falls between {@code start} and {@code end}. We join to the
     * Feedback entity because the date is stored there, not on
     * FeedbackAnalysis.
     */
    @Query("""
        SELECT fa FROM FeedbackAnalysis fa
        JOIN fa.feedback f
        WHERE f.feedbackDate BETWEEN :start AND :end
        ORDER BY f.feedbackDate
    """)
    List<FeedbackAnalysis> findByFeedbackDateBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /**
     * Spring Data builds this query just from the method name: "find
     * all, ordered by id, descending (newest first)". Pageable tells
     * it which page number and how many rows per page.
     */
    Page<FeedbackAnalysis> findAllByOrderByIdDesc(Pageable pageable);
}
