package com.example.feedbackAnalysis.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletResponse;

import com.example.feedbackAnalysis.dto.DashboardResponse;
import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.entity.UserFeedback;
import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.exception.AiServiceException;
import com.example.feedbackAnalysis.exception.InvalidCsvException;
import com.example.feedbackAnalysis.service.CsvReaderService;
import com.example.feedbackAnalysis.service.CsvValidationService;
import com.example.feedbackAnalysis.service.FeedbackAnalysisService;
import com.example.feedbackAnalysis.service.FeedbackProcessingService;
import com.example.feedbackAnalysis.service.FeedbackService;
import com.example.feedbackAnalysis.service.OpenAiService;
import com.example.feedbackAnalysis.service.PieChartService;
import com.example.feedbackAnalysis.service.UserFeedbackService;

import lombok.extern.slf4j.Slf4j;

/**
 * This controller is different from FeedbackController: instead of
 * returning JSON, it returns the NAME of a Thymeleaf page to show
 * (like "landing", "submit", "analytics"). Spring then finds the
 * matching .html file in src/main/resources/templates and renders it.
 */
@Slf4j
@Controller
public class WebController {

    private final FeedbackService feedbackService;
    private final FeedbackProcessingService feedbackProcessingService;
    private final FeedbackAnalysisService feedbackAnalysisService;
    private final OpenAiService openAiService;
    private final CsvValidationService csvValidationService;
    private final CsvReaderService csvReaderService;
    private final UserFeedbackService userFeedbackService;
    private final PieChartService pieChartService;

    public WebController(FeedbackService feedbackService,
                          FeedbackProcessingService feedbackProcessingService,
                          FeedbackAnalysisService feedbackAnalysisService,
                          OpenAiService openAiService,
                          CsvValidationService csvValidationService,
                          CsvReaderService csvReaderService,
                          UserFeedbackService userFeedbackService,
                          PieChartService pieChartService) {
        this.feedbackService = feedbackService;
        this.feedbackProcessingService = feedbackProcessingService;
        this.feedbackAnalysisService = feedbackAnalysisService;
        this.openAiService = openAiService;
        this.csvValidationService = csvValidationService;
        this.csvReaderService = csvReaderService;
        this.userFeedbackService = userFeedbackService;
        this.pieChartService = pieChartService;
    }

    /**
     * The very first page anyone sees. It just shows 2 buttons - one
     * for a regular user (single ticket submission only) and one for
     * the CX team (the full dashboard). No real login/authentication
     * happens here - it's just a simple fork in the road so each type
     * of visitor lands on the right page.
     */
    @GetMapping("/")
    public String home() {
        return "landing";
    }

    // The longest a single feedback message is allowed to be. This
    // keeps the CSV upload path and the single-message form consistent
    // with each other, and avoids sending huge amounts of text to the
    // AI in one go.
    private static final int MAX_MESSAGE_LENGTH = 2000;

    // ---------- USER SIDE (regular customers) ----------
    // A user can only submit one ticket at a time here - no CSV
    // upload, no analysis button, no dashboard. That's all CX-only.

    /** Shows the single-ticket submission form for regular users. */
    @GetMapping("/user/submit")
    public String userSubmitPage(Model model) {
        return "user-submit";
    }

    /**
     * Handles the "submit one ticket" form on the user page. The HTML
     * form already has a "required" attribute on the textarea, but
     * that only stops a normal click in a browser - it doesn't stop
     * someone submitting the form some other way with an empty or
     * whitespace-only message. So we check again here, on the server,
     * which can't be skipped.
     */
    @PostMapping("/user/submit")
    public String submitUserTicket(@RequestParam String message, RedirectAttributes redirectAttributes) {
        if (message == null || message.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "Feedback message cannot be empty.");
            return "redirect:/user/submit";
        }

        if (message.trim().length() > MAX_MESSAGE_LENGTH) {
            redirectAttributes.addFlashAttribute("message",
                    "Feedback message is too long (max " + MAX_MESSAGE_LENGTH + " characters).");
            return "redirect:/user/submit";
        }

        // This goes into its own "user_feedbacks" inbox table, NOT the
        // main "feedback" table the AI analysis pipeline uses - see
        // UserFeedback for why. The CX team exports this inbox as a
        // CSV and re-uploads it through the normal CSV upload flow
        // when they're ready to actually have it analyzed.
        UserFeedback ticket = new UserFeedback();
        ticket.setMessage(message.trim());
        userFeedbackService.saveTicket(ticket);

        log.info("New ticket submitted by a user (length: {} characters)", message.trim().length());
        redirectAttributes.addFlashAttribute("message", "Your feedback has been submitted. Thank you!");
        return "redirect:/user/submit";
    }

    // ---------- CX TEAM SIDE ----------

    /**
     * The CX team's landing page. This used to also have a "submit
     * one message" form, but that's now only on the user side (see
     * above) - the CX team's job here is uploading a batch (CSV) and
     * kicking off analysis.
     */
    @GetMapping("/submit")
    public String submitPage(Model model) {
        // How many feedback rows are still waiting to be analysed.
        // The "Start Analysis" button is only enabled when this is > 0.
        int unprocessedCount = feedbackService.getUnprocessedFeedbacks().size();
        model.addAttribute("unprocessedCount", unprocessedCount);
        return "submit";
    }

    /**
     * Shows every ticket sitting in the user inbox (see UserFeedback)
     * that hasn't been exported yet, with a button to export the
     * whole list as a CSV file.
     */
    @GetMapping("/submit/unprocessed")
    public String unprocessedTicketsPage(Model model) {
        List<UserFeedback> unprocessed = userFeedbackService.getAllTickets();
        model.addAttribute("unprocessed", unprocessed);
        return "unprocessed-tickets";
    }

    /**
     * Downloads every ticket currently in the user inbox as a CSV
     * file, then deletes them from the inbox so they don't show up
     * again next time (see UserFeedbackService.deleteTickets). We use
     * the same commons-csv library already used to READ uploaded CSVs
     * (see CsvReaderService) - here we just use it to WRITE one
     * instead, straight to the response so the browser downloads it.
     */
    @GetMapping("/submit/unprocessed/export")
    public void exportUnprocessedTickets(HttpServletResponse response) throws IOException {
        List<UserFeedback> tickets = userFeedbackService.getAllTickets();

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=unprocessed_tickets.csv");

        try (CSVPrinter csvPrinter = new CSVPrinter(response.getWriter(),
                CSVFormat.DEFAULT.builder()
                .setHeader("id", "message", "date")
                .build()
            )) {
            for (UserFeedback ticket : tickets) {
                csvPrinter.printRecord(ticket.getId(), ticket.getMessage(), ticket.getSubmittedAt());
            }
        }

        userFeedbackService.deleteTickets(tickets);
        log.info("Exported {} tickets as CSV and removed them from the inbox", tickets.size());
    }

    /** Handles the "upload a CSV file" form. */
    @PostMapping("/submit/upload")
    public String uploadCsv(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes) {
        try {
            csvValidationService.validateFile(file);
            List<Feedback> feedbacks = csvReaderService.csvReader(file);
            feedbackService.saveFeedbacks(feedbacks);
            log.info("CSV upload succeeded: {} feedback entries saved", feedbacks.size());
            redirectAttributes.addFlashAttribute("message", feedbacks.size() + " feedback entries uploaded.");
        } catch (InvalidCsvException e) {
            log.warn("CSV upload failed: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("message", "Upload failed: " + e.getMessage());
        }
        return "redirect:/submit";
    }

    /** Handles the "Start Analysis" button. */
    @PostMapping("/submit/analyze")
    public String startAnalysis(RedirectAttributes redirectAttributes) {
        log.info("Batch analysis started");
        try {
            feedbackProcessingService.processBatch();
            log.info("Batch analysis completed successfully");
            redirectAttributes.addFlashAttribute("message", "Analysis complete.");
        } catch (AiServiceException e) {
            // If the AI call fails partway through (e.g. a bad API
            // key), we stop and show a clear message instead of
            // letting the error crash the page. Whatever feedback was
            // already analysed before the failure is still saved.
            log.error("Batch analysis failed: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("message", "Analysis failed: " + e.getMessage());
        }
        return "redirect:/submit";
    }

    // ---------- ANALYTICS PAGE ----------

    /**
     * Builds the analytics dashboard: picks the date range (day,
     * range, or month - defaulting to the past 7 days), then gathers
     * the AI summary, recurring themes, dashboard counts, chart
     * colors, and a page of recently analysed feedback for that range.
     */
    @GetMapping("/analytics")
    public String analytics(
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer monthNumber,
            @RequestParam(required = false) Integer monthYear,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        LocalDate rangeStart;
        LocalDate rangeEnd;

        if ("day".equals(mode) && day != null) {
            rangeStart = day;
            rangeEnd = day;
        } else if ("month".equals(mode) && monthNumber != null && monthYear != null) {
            YearMonth month = YearMonth.of(monthYear, monthNumber);
            rangeStart = month.atDay(1);
            rangeEnd = month.atEndOfMonth();
        } else if ("range".equals(mode) && from != null && to != null) {
            rangeStart = from;
            rangeEnd = to;
        } else {
            // Default: the past 7 days, including today.
            rangeEnd = LocalDate.now();
            rangeStart = rangeEnd.minusDays(6);
            mode = "range";
        }

        // The dashboard numbers (for the pie charts).
        DashboardResponse dashboard = feedbackAnalysisService.getDashboard(rangeStart, rangeEnd);

        // The written summary paragraph, based on the same date range.
        // If the AI call fails for any reason (bad API key, OpenAI is
        // down, etc.), we don't want the WHOLE analytics page to
        // break - the charts and table below still have nothing to do
        // with this call, so they should still show up fine. We just
        // show a plain message in place of the summary instead.
        List<FeedbackAnalysis> analysesInRange = feedbackAnalysisService.getFeedbackBetweenDates(rangeStart, rangeEnd);
        String summary;
        try {
            summary = openAiService.generateSummary(analysesInRange);
        } catch (AiServiceException e) {
            summary = e.getMessage();
        }

        // The themes that show up most often in this date range.
        List<Map.Entry<String, Integer>> topThemes = feedbackAnalysisService.getTopThemes(analysesInRange, 5);

        // The paged list of recently analysed feedback, shown at the bottom.
        Page<FeedbackAnalysis> recentPage = feedbackAnalysisService.getRecentAnalysedFeedback(page, size);

        // A short list of years to fill the "Year" dropdown with
        // (this year and the 4 years before it).
        int currentYear = LocalDate.now().getYear();
        List<Integer> years = new ArrayList<>();
        for (int year = currentYear; year >= currentYear - 4; year--) {
            years.add(year);
        }

        // The 3 pie charts, built as inline SVG markup (see
        // PieChartService) so hovering over a slice shows a native
        // browser tooltip with its label, count, and percentage - no
        // JavaScript needed.
        String sentimentChartSvg = pieChartService.generateSentimentChart(dashboard.getSentimentCounts());
        String categoryChartSvg = pieChartService.generateCategoryChart(dashboard.getCategoryCounts());
        String urgencyChartSvg = pieChartService.generateUrgencyChart(dashboard.getUrgencyCounts());

        model.addAttribute("mode", mode);
        model.addAttribute("rangeStart", rangeStart);
        model.addAttribute("rangeEnd", rangeEnd);
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("summary", summary);
        model.addAttribute("sentimentChartSvg", sentimentChartSvg);
        model.addAttribute("categoryChartSvg", categoryChartSvg);
        model.addAttribute("urgencyChartSvg", urgencyChartSvg);
        model.addAttribute("topThemes", topThemes);
        model.addAttribute("recentPage", recentPage);
        model.addAttribute("page", page);
        model.addAttribute("size", size);
        model.addAttribute("years", years);
        model.addAttribute("selectedMonthNumber", monthNumber);
        model.addAttribute("selectedMonthYear", monthYear);

        // These let the page color "POSITIVE"/"NEGATIVE"/etc. text the
        // exact same colors used in the pie chart images.
        Map<String, String> sentimentColors = new LinkedHashMap<>();
        sentimentColors.put("POSITIVE", PieChartService.POSITIVE_COLOR);
        sentimentColors.put("NEUTRAL", PieChartService.NEUTRAL_COLOR);
        sentimentColors.put("NEGATIVE", PieChartService.NEGATIVE_COLOR);

        Map<String, String> urgencyColors = new LinkedHashMap<>();
        urgencyColors.put("HIGH", PieChartService.HIGH_COLOR);
        urgencyColors.put("MEDIUM", PieChartService.MEDIUM_COLOR);
        urgencyColors.put("LOW", PieChartService.LOW_COLOR);

        // The Category chart uses a rotating palette instead of one
        // fixed color per value. We walk through Category.values() in
        // the exact same order the pie chart image does, so category
        // number 0 always gets palette color 0, category 1 always gets
        // palette color 1, and so on - keeping the legend box colors
        // lined up with the actual chart slices.
        Map<String, String> categoryColors = new LinkedHashMap<>();
        Category[] categories = Category.values();
        String[] palette = PieChartService.CATEGORY_PALETTE_HEX;
        for (int i = 0; i < categories.length; i++) {
            categoryColors.put(categories[i].getDisplayName(), palette[i % palette.length]);
        }

        model.addAttribute("sentimentColors", sentimentColors);
        model.addAttribute("urgencyColors", urgencyColors);
        model.addAttribute("categoryColors", categoryColors);

        return "analytics";
    }
}
