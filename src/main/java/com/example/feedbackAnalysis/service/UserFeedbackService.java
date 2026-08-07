package com.example.feedbackAnalysis.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.feedbackAnalysis.entity.UserFeedback;
import com.example.feedbackAnalysis.repository.UserFeedbackRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Handles the simple "inbox" of raw tickets users have typed in
 * themselves (see /user/submit) - completely separate from the
 * "feedback" table that the AI analysis pipeline uses.
 */
@Slf4j
@Service
public class UserFeedbackService {

    private final UserFeedbackRepository userFeedbackRepository;

    public UserFeedbackService(UserFeedbackRepository userFeedbackRepository) {
        this.userFeedbackRepository = userFeedbackRepository;
    }

    /** Saves one ticket a user just typed in to the inbox. */
    public UserFeedback saveTicket(UserFeedback ticket) {
        return userFeedbackRepository.save(ticket);
    }

    /** Returns every ticket currently sitting in the inbox, waiting to be exported. */
    public List<UserFeedback> getAllTickets() {
        return userFeedbackRepository.findAll();
    }

    /**
     * Called right after a batch of tickets has been written out to a
     * CSV file, so the same tickets don't keep showing up in the inbox
     * (and don't get exported twice) once they've been handed off.
     */
    public void deleteTickets(List<UserFeedback> tickets) {
        userFeedbackRepository.deleteAll(tickets);
        log.info("Deleted {} exported user tickets from the inbox", tickets.size());
    }
}
