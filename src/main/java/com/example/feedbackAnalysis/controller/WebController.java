package com.example.feedbackAnalysis.controller;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.feedbackAnalysis.dto.DashboardResponse;
import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.entity.FeedbackAnalysis;
import com.example.feedbackAnalysis.enums.Category;
import com.example.feedbackAnalysis.exception.InvalidCsvException;
import com.example.feedbackAnalysis.service.CsvReaderService;
import com.example.feedbackAnalysis.service.CsvValidationService;
import com.example.feedbackAnalysis.service.FeedbackAnalysisService;
import com.example.feedbackAnalysis.service.FeedbackProcessingService;
import com.example.feedbackAnalysis.service.FeedbackService;
import com.example.feedbackAnalysis.service.OpenAiService;
import com.example.feedbackAnalysis.service.PieChartService;

/**
 * This controller is different from FeedbackController: instead of
 * returning JSON, it returns the NAME of a Thymeleaf page to show
 * (like "home", "submit", "analytics"). Spring then finds the matching
 * .html file in src/main/resources/templates and renders it.
 */
@Controller
public class WebController {

    private final FeedbackService feedbackService;
    private final FeedbackProcessingService feedbackProcessingService;
    private final FeedbackAnalysisService feedbackAnalysisService;
    private final OpenAiService openAiService;
    private final CsvValidationService csvValidationService;
    private final CsvReaderService csvReaderService;

    public WebController(FeedbackService feedbackService,
                          FeedbackProcessingService feedbackProcessingService,
                          FeedbackAnalysisService feedbackAnalysisService,
                          OpenAiService openAiService,
                          CsvValidationService csvValidationService,
                          CsvReaderService csvReaderService) {
        this.feedbackService = feedbackService;
        this.feedbackProcessingService = feedbackProcessingService;
        this.feedbackAnalysisService = feedbackAnalysisService;
        this.openAiService = openAiService;
        this.csvValidationService = csvValidationService;
        this.csvReaderService = csvReaderService;
    }

    // There's no separate home page anymore - a sidebar (see
    // templates/fragments/sidebar.html) is now on every page instead.
    // Opening the site at "/" just sends you straight to the submit
    // page, since that's the default screen you want to see first.
    @GetMapping("/")
    public String home() {
        return "redirect:/submit";
    }

    // ---------- SUBMIT PAGE ----------

    @GetMapping("/submit")
    public String submitPage(Model model) {
        // How many feedback rows are still waiting to be analysed.
        // The "Start Analysis" button is only enabled when this is > 0.
        int unprocessedCount = feedbackService.getUnproccesedFeedbacks().size();
        model.addAttribute("unprocessedCount", unprocessedCount);
        return "submit";
    }

    // Handles the "submit one feedback message" form.
    @PostMapping("/submit/feedback")
    public String submitOneFeedback(@RequestParam String message, RedirectAttributes redirectAttributes) {
        Feedback feedback = new Feedback();
        feedback.setMessage(message);
        feedbackService.saveFeedback(feedback);

        redirectAttributes.addFlashAttribute("message", "Feedback submitted.");
        return "redirect:/submit";
    }

    // Handles the "upload a CSV file" form.
    @PostMapping("/submit/upload")
    public String uploadCsv(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes) {
        try {
            csvValidationService.validateFile(file);
            List<Feedback> feedbacks = csvReaderService.csvReader(file);
            feedbackService.saveFeedbacks(feedbacks);
            redirectAttributes.addFlashAttribute("message", feedbacks.size() + " feedback entries uploaded.");
        } catch (InvalidCsvException e) {
            redirectAttributes.addFlashAttribute("message", "Upload failed: " + e.getMessage());
        }
        return "redirect:/submit";
    }

    // Handles the "Start Analysis" button.
    @PostMapping("/submit/analyze")
    public String startAnalysis(RedirectAttributes redirectAttributes) {
        feedbackProcessingService.processBatch();
        redirectAttributes.addFlashAttribute("message", "Analysis complete.");
        return "redirect:/submit";
    }

    // ---------- ANALYTICS PAGE ----------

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
        List<FeedbackAnalysis> analysesInRange = feedbackAnalysisService.getFeedbackBetweenDates(rangeStart, rangeEnd);
        String summary = openAiService.generateSummary(analysesInRange);

        // The paged list of recently analysed feedback, shown at the bottom.
        Page<FeedbackAnalysis> recentPage = feedbackAnalysisService.getRecentAnalysedFeedback(page, size);

        // A short list of years to fill the "Year" dropdown with
        // (this year and the 4 years before it).
        int currentYear = LocalDate.now().getYear();
        List<Integer> years = new ArrayList<>();
        for (int year = currentYear; year >= currentYear - 4; year--) {
            years.add(year);
        }

        model.addAttribute("mode", mode);
        model.addAttribute("rangeStart", rangeStart);
        model.addAttribute("rangeEnd", rangeEnd);
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("summary", summary);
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
