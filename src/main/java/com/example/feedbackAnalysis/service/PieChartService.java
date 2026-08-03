package com.example.feedbackAnalysis.service;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;

/**
 * Draws a simple pie chart as a PNG image, using nothing but plain Java
 * (java.awt.Graphics2D) - no JavaScript charting library involved.
 * The image only contains the colored slices - no text at all (not
 * even a title), so it looks like a plain, normal chart. Which color
 * means what, and the counts for each, are shown separately on the
 * page itself (see analytics.html's "legend" list), in matching
 * colors, so that information isn't lost - it's just easier to read
 * as real HTML text instead of being drawn onto the picture.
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
    // These are kept as text (hex codes) FIRST, so the exact same
    // colors can also be used on the page itself (see WebController's
    // "categoryColors" map) - one single list of colors, used both to
    // draw the image and to color the legend boxes next to it.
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

    private final Color[] categoryPalette = buildCategoryPalette();

    private static Color[] buildCategoryPalette() {
        Color[] colors = new Color[CATEGORY_PALETTE_HEX.length];
        for (int i = 0; i < CATEGORY_PALETTE_HEX.length; i++) {
            colors[i] = Color.decode(CATEGORY_PALETTE_HEX[i]);
        }
        return colors;
    }

    /** Draws the sentiment pie chart (green/blue/red) as PNG bytes. */
    public byte[] generateSentimentChart(Map<String, Integer> data) throws IOException {
        return drawPieChart(data, this::colorForSentiment);
    }

    /** Draws the urgency pie chart (red/orange/yellow) as PNG bytes. */
    public byte[] generateUrgencyChart(Map<String, Integer> data) throws IOException {
        return drawPieChart(data, this::colorForUrgency);
    }

    /** Draws the category pie chart (rotating palette) as PNG bytes. */
    public byte[] generateCategoryChart(Map<String, Integer> data) throws IOException {
        return drawPieChart(data, this::colorForCategory);
    }

    private Color colorForSentiment(int indexInMap, String label) {
        return switch (label) {
            case "POSITIVE" -> Color.decode(POSITIVE_COLOR);
            case "NEGATIVE" -> Color.decode(NEGATIVE_COLOR);
            case "NEUTRAL" -> Color.decode(NEUTRAL_COLOR);
            default -> Color.GRAY;
        };
    }

    private Color colorForUrgency(int indexInMap, String label) {
        return switch (label) {
            case "HIGH" -> Color.decode(HIGH_COLOR);
            case "MEDIUM" -> Color.decode(MEDIUM_COLOR);
            case "LOW" -> Color.decode(LOW_COLOR);
            default -> Color.GRAY;
        };
    }

    private Color colorForCategory(int indexInMap, String label) {
        return categoryPalette[indexInMap % categoryPalette.length];
    }

    // A small functional interface, so we can pass "how to pick a color"
    // into drawPieChart() as a parameter.
    private interface ColorPicker {
        Color colorFor(int index, String label);
    }

    private byte[] drawPieChart(Map<String, Integer> data, ColorPicker colorPicker) throws IOException {
        int width = 220;
        int height = 220;

        // TYPE_INT_ARGB (instead of TYPE_INT_RGB) means this image can
        // have transparent pixels. We simply never paint a background
        // color below, so the whole image starts out - and stays -
        // transparent. That lets the dark page/card color show through
        // around the pie itself, instead of a white square.
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();

        int total = 0;
        for (int value : data.values()) {
            total += value;
        }

        int pieX = 10;
        int pieY = 10;
        int pieSize = 200;

        if (total == 0) {
            // The only text this image ever shows - a plain status
            // message when there's simply nothing to draw yet. Light
            // gray so it's still readable against a dark background.
            g2.setColor(new Color(180, 180, 180));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g2.drawString("No data", pieX + 60, pieY + 105);
        } else {
            double startAngle = 0;
            int index = 0;

            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                if (entry.getValue() == 0) {
                    index++;
                    continue;
                }

                double sliceAngle = 360.0 * entry.getValue() / total;
                g2.setColor(colorPicker.colorFor(index, entry.getKey()));
                g2.fillArc(pieX, pieY, pieSize, pieSize, (int) Math.round(startAngle), (int) Math.round(sliceAngle));

                startAngle += sliceAngle;
                index++;
            }
        }

        g2.dispose();

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(image, "png", outputStream);
        return outputStream.toByteArray();
    }
}
