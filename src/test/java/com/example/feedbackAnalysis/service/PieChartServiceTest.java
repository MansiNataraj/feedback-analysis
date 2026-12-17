package com.example.feedbackAnalysis.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class PieChartServiceTest {

    private final PieChartService service = new PieChartService();

    @Test
    void emptyDataShowsNoDataRing() {
        Map<String, Integer> data = new LinkedHashMap<>();
        data.put("POSITIVE", 0);
        data.put("NEGATIVE", 0);

        String svg = service.generateSentimentChart(data);

        assertTrue(svg.contains("No data"));
        assertFalse(svg.contains(PieChartService.POSITIVE_COLOR));
    }

    @Test
    void sentimentSlicesUseFixedColorsAndPercentages() {
        Map<String, Integer> data = new LinkedHashMap<>();
        data.put("POSITIVE", 3);
        data.put("NEGATIVE", 1);

        String svg = service.generateSentimentChart(data);

        assertTrue(svg.contains(PieChartService.POSITIVE_COLOR));
        assertTrue(svg.contains(PieChartService.NEGATIVE_COLOR));
        assertTrue(svg.contains("POSITIVE: 3 (75.00%)"));
        assertTrue(svg.contains("NEGATIVE: 1 (25.00%)"));
    }

    @Test
    void zeroValueSlicesAreSkipped() {
        Map<String, Integer> data = new LinkedHashMap<>();
        data.put("HIGH", 2);
        data.put("MEDIUM", 0);

        String svg = service.generateUrgencyChart(data);

        assertTrue(svg.contains(PieChartService.HIGH_COLOR));
        assertFalse(svg.contains("MEDIUM:"));
    }

    @Test
    void categoryLabelsAreXmlEscaped() {
        Map<String, Integer> data = new LinkedHashMap<>();
        data.put("Login & Account (IAM)", 1);

        String svg = service.generateCategoryChart(data);

        assertTrue(svg.contains("Login &amp; Account (IAM): 1 (100.00%)"));
    }

    @Test
    void categoryChartUsesPaletteInOrder() {
        Map<String, Integer> data = new LinkedHashMap<>();
        data.put("A", 1);
        data.put("B", 1);

        String svg = service.generateCategoryChart(data);

        assertTrue(svg.contains(PieChartService.CATEGORY_PALETTE_HEX[0]));
        assertTrue(svg.contains(PieChartService.CATEGORY_PALETTE_HEX[1]));
    }

    @Test
    void chartIsWellFormedSvgElement() {
        String svg = service.generateSentimentChart(Map.of("NEUTRAL", 2));

        assertTrue(svg.startsWith("<svg"));
        assertTrue(svg.endsWith("</svg>"));
    }
}
