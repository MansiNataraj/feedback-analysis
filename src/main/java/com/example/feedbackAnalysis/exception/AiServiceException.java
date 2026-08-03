package com.example.feedbackAnalysis.exception;

/**
 * Thrown whenever a call to the AI (OpenAI) fails - for example, an
 * invalid API key, no internet connection, or OpenAI being down.
 * We catch the real (much more technical) error inside OpenAiService
 * and re-throw it as this simple exception instead, with a plain
 * message that's safe to show directly to a user on the page.
 */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message) {
        super(message);
    }

    // This second version also keeps hold of the ORIGINAL error
    // (the "cause") that came from OpenAI. We use this one so the
    // real, technical reason still shows up in the server's terminal
    // logs, even though the user only ever sees the plain message.
    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
