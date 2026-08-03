package com.example.feedbackAnalysis.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.feedbackAnalysis.service.ServerStartupInfo;

/**
 * A tiny endpoint the browser quietly checks every few seconds (see
 * fragments/loading-overlay.html) to notice if the server has been
 * restarted while a page was left open.
 */
@RestController
public class SystemController {

    private final ServerStartupInfo serverStartupInfo;

    public SystemController(ServerStartupInfo serverStartupInfo) {
        this.serverStartupInfo = serverStartupInfo;
    }

    /** Returns the exact moment (in milliseconds) this run of the app started. */
    @GetMapping("/system/startup-time")
    public String getStartupTime() {
        return String.valueOf(serverStartupInfo.getStartedAt());
    }
}
