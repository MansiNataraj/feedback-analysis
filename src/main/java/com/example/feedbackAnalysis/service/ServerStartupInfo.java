package com.example.feedbackAnalysis.service;

import org.springframework.stereotype.Component;

/**
 * A very small class with one job: remember the exact moment this
 * copy of the app started running.
 *
 * Spring creates exactly ONE of these (it's a singleton bean) each
 * time the application starts up, so "startedAt" gets a brand new
 * value every time you restart the server - it's basically a unique
 * ID for "this particular run of the app".
 *
 * The browser can compare this value to what it saw when the page
 * first loaded, to notice "oh, the server has restarted since I
 * opened this tab" (see fragments/loading-overlay.html).
 */
@Component
public class ServerStartupInfo {

    private final long startedAt = System.currentTimeMillis();

    public long getStartedAt() {
        return startedAt;
    }
}
