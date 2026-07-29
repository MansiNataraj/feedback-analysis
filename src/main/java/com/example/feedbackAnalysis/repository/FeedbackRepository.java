package com.example.feedbackAnalysis.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.feedbackAnalysis.entity.Feedback;

public interface FeedbackRepository extends JpaRepository<Feedback,Long>{
    
}
