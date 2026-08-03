package com.example.feedbackAnalysis.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.feedbackAnalysis.entity.Feedback;

public interface FeedbackRepository extends JpaRepository<Feedback,Long>{
    

        @Query("""
            SELECT f FROM Feedback f
            WHERE NOT EXISTS( 
            SELECT fa
            FROM FeedbackAnalysis fa
            WHERE fa.feedback.id = f.id
                        )
            ORDER BY f.id
        """)

        public List<Feedback> getUnprocessedFeedbacks();
        
    
}
