package com.example.feedbackAnalysis.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.feedbackAnalysis.entity.FeedbackAnalysis;

public interface FeedbackAnalysisRepository extends JpaRepository<FeedbackAnalysis,Long>{
    
}
