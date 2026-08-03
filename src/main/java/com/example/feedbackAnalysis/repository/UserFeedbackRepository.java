package com.example.feedbackAnalysis.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.feedbackAnalysis.entity.UserFeedback;

/**
 * Nothing custom needed here - JpaRepository already gives us
 * save(), findAll(), and deleteAll() for free, which is all the
 * "inbox" of user tickets needs (see UserFeedbackService).
 */
public interface UserFeedbackRepository extends JpaRepository<UserFeedback, Long> {
}
