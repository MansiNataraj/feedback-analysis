package com.example.feedbackAnalysis.service;

import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * Draws a simple pie chart as inline SVG markup (a plain String of
 * HTML-ish markup, not a picture file) - no JavaScript and no
 * charting library involved.
 *
 * Each slice is drawn as a ring segment using a well-known SVG trick:
 * a circle with a very thick stroke (as thick as its own radius) ends
 * up looking like a solid pie slice instead of a thin ring, and
 * "stroke-dasharray"/"stroke-dashoffset" controls exactly how much of
 * the circle's outline that stroke covers.
 *
 * Every slice also has a small &lt;title&gt; element inside it. That's
 * a standard HTML/SVG feature - browsers automatically show it as a
 * tooltip when you hover over that slice, with no JavaScript needed
 * at all, which is what shows the label/count/percentage on hover.
 */
@Service
public class PieChartService {

    // Fixed colors so sentiment always looks the same everywhere.
    public static final String POSITIVE_COLOR = "#2ecc71"; // green
    public static final String NEUTRAL_COLOR = "#3498db";  // blue
    public static final String NEGATIVE_COLOR = "#e74c3c"; // red

    // Fixed colors for urgency.
    public static final String HIGH_COLOR = "#e74c3c";   // red
    public static final String MEDIUM_COLOR = "#e67e22"; // orange
    public static final String LOW_COLOR = "#f1c40f";    // yellow

    // A general rotating palette, used only for the Category chart
    // (categories don't have one fixed "correct" color each).
    // These are kept as text (hex codes) so the exact same colors can
    // also be used on the page itself (see WebController's
    // "categoryColors" map) - one single list of colors, used both to
    // draw the chart and to color the legend boxes next to it.
    public static final String[] CATEGORY_PALETTE_HEX = {
            "#4e79a7",
            "#f28e2b",
            "#76b7b2",
            "#59a14f",
            "#b07aa1",
            "#9c8558",
            "#8c8c8c",
            "#d75cad"
    };

    /** Builds the sentiment pie chart (green/blue/red) as inline SVG markup. */
    public String generateSentimentChart(Map<String, Integer> data) {
        return buildPieChartSvg(data, this::colorForSentiment);
    }

    /** Builds the urgency pie chart (red/orange/yellow) as inline SVG markup. */
    public String generateUrgencyChart(Map<String, Integer> data) {
        return buildPieChartSvg(data, this::colorForUrgency);
    }

    /** Builds the category pie chart (rotating palette) as inline SVG markup. */
    public String generateCategoryChart(Map<String, Integer> data) {
        return buildPieChartSvg(data, this::colorForCategory);
    }

    private String colorForSentiment(int indexInMap, String label) {
        return switch (label) {
            case "POSITIVE" -> POSITIVE_COLOR;
            case "NEGATIVE" -> NEGATIVE_COLOR;
            case "NEUTRAL" -> NEUTRAL_COLOR;
            default -> "#808080";
        };
    }

    private String colorForUrgency(int indexInMap, String label) {
        return switch (label) {
            case "HIGH" -> HIGH_COLOR;
            case "MEDIUM" -> MEDIUM_COLOR;
            case "LOW" -> LOW_COLOR;
            default -> "#808080";
        };
    }

    private String colorForCategory(int indexInMap, String label) {
        return CATEGORY_PALETTE_HEX[indexInMap % CATEGORY_PALETTE_HEX.length];
    }

    // A small functional interface, so we can pass "how to pick a color"
    // into buildPieChartSvg() as a parameter.
    private interface ColorPicker {
        String colorFor(int index, String label);
    }

    private String buildPieChartSvg(Map<String, Integer> data, ColorPicker colorPicker) {
        int size = 220;
        int center = size / 2;
        int ringRadius = 55;                  // the visible radius of the pie
        int strokeWidth = ringRadius * 2;     // as thick as the radius itself, so it fills solid (center to edge)
        double circumference = 2 * Math.PI * ringRadius;

        int total = 0;
        for (int value : data.values()) {
            total += value;
        }

        StringBuilder svg = new StringBuilder();
        svg.append("<svg viewBox=\"0 0 ").append(size).append(' ').append(size)
                .append("\" xmlns=\"http://www.w3.org/2000/svg\" role=\"img\">");

        if (total == 0) {
            // The only fallback this chart ever shows - a plain "No
            // data" ring when there's simply nothing to draw yet.
            svg.append("<circle cx=\"").append(center).append("\" cy=\"").append(center)
                    .append("\" r=\"").append(ringRadius)
                    .append("\" fill=\"none\" stroke=\"#555555\" stroke-width=\"2\">")
                    .append("<title>No data</title></circle>")
                    .append("<text x=\"").append(center).append("\" y=\"").append(center)
                    .append("\" text-anchor=\"middle\" dominant-baseline=\"middle\" fill=\"#b4b4b4\" font-size=\"13\">No data</text>");
        } else {
            // Rotate the whole group so the first slice starts at the
            // top (12 o'clock) instead of the default 3 o'clock - this
            // is purely cosmetic.
            svg.append("<g transform=\"rotate(-90 ").append(center).append(' ').append(center).append(")\">");

            double offsetSoFar = 0;
            int index = 0;

            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                int value = entry.getValue();
                if (value == 0) {
                    index++;
                    continue;
                }

                double fraction = (double) value / total;
                double sliceLength = circumference * fraction;
                double percentage = fraction * 100;
                String color = colorPicker.colorFor(index, entry.getKey());

                svg.append("<circle cx=\"").append(center).append("\" cy=\"").append(center)
                        .append("\" r=\"").append(ringRadius)
                        .append("\" fill=\"none\" stroke=\"").append(color)
                        .append("\" stroke-width=\"").append(strokeWidth)
                        .append("\" stroke-dasharray=\"").append(formatNumber(sliceLength))
                        .append(' ').append(formatNumber(circumference - sliceLength))
                        .append("\" stroke-dashoffset=\"").append(formatNumber(-offsetSoFar))
                        .append("\"><title>").append(escapeXml(entry.getKey())).append(": ")
                        .append(value).append(" (").append(formatNumber(percentage))
                        .append("%)</title></circle>");

                offsetSoFar += sliceLength;
                index++;
            }

            svg.append("</g>");
        }

        svg.append("</svg>");
        return svg.toString();
    }

    // Always formats with a "." decimal point (never a ",", which
    // some locales use by default) - SVG attributes only understand
    // ".", so this keeps the chart working no matter the server's
    // locale settings.
    private String formatNumber(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    // A couple of feedback categories (e.g. "Login & Account (IAM)")
    // contain characters like "&" that aren't safe to drop directly
    // into XML/SVG text - this swaps them for their safe equivalents.
    private String escapeXml(String text) {
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
