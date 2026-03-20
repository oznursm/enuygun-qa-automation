package com.enuygun.qa.util;

import com.enuygun.qa.model.AirlinePriceStats;
import com.enuygun.qa.model.FlightCard;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

public final class ChartUtils {

    private ChartUtils() {
    }

    public static void writeAirlineSummaryChart(Path target, List<AirlinePriceStats> stats) {
        BufferedImage image = new BufferedImage(1400, 850, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        configure(graphics);

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.setColor(new Color(19, 23, 23));
        graphics.setFont(new Font("Segoe UI", Font.BOLD, 28));
        graphics.drawString("Airline Price Summary", 50, 60);

        graphics.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        graphics.setColor(new Color(92, 104, 115));
        graphics.drawString("Min, average and max ticket prices by airline", 50, 92);

        int chartTop = 140;
        int chartLeft = 120;
        int chartWidth = 1180;
        int rowHeight = 80;

        BigDecimal maxValue = stats.stream()
                .flatMap(item -> List.of(item.minPrice(), item.averagePrice(), item.maxPrice()).stream())
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ONE);

        Color minColor = new Color(60, 145, 230);
        Color avgColor = new Color(45, 196, 77);
        Color maxColor = new Color(229, 115, 115);

        graphics.setFont(new Font("Segoe UI", Font.BOLD, 14));
        graphics.setColor(new Color(19, 23, 23));
        graphics.drawString("Legend:", 50, 122);
        drawLegendItem(graphics, minColor, "Min", 130);
        drawLegendItem(graphics, avgColor, "Average", 220);
        drawLegendItem(graphics, maxColor, "Max", 345);

        graphics.setColor(new Color(215, 221, 219));
        for (int i = 0; i <= 5; i++) {
            int x = chartLeft + (chartWidth * i / 5);
            graphics.drawLine(x, chartTop - 10, x, chartTop + rowHeight * stats.size());
            String label = maxValue.multiply(BigDecimal.valueOf(i))
                    .divide(BigDecimal.valueOf(5), 0, RoundingMode.HALF_UP)
                    .toPlainString() + " TL";
            graphics.setColor(new Color(92, 104, 115));
            graphics.drawString(label, x - 15, chartTop + rowHeight * stats.size() + 30);
            graphics.setColor(new Color(215, 221, 219));
        }

        int y = chartTop;
        for (AirlinePriceStats item : stats) {
            graphics.setColor(new Color(19, 23, 23));
            graphics.setFont(new Font("Segoe UI", Font.BOLD, 16));
            graphics.drawString(item.airline() + " (" + item.flightCount() + ")", 50, y + 24);

            drawMetricBar(graphics, chartLeft, y, chartWidth, maxValue, item.minPrice(), minColor, "Min");
            drawMetricBar(graphics, chartLeft, y + 20, chartWidth, maxValue, item.averagePrice(), avgColor, "Avg");
            drawMetricBar(graphics, chartLeft, y + 40, chartWidth, maxValue, item.maxPrice(), maxColor, "Max");

            y += rowHeight;
        }

        graphics.dispose();
        writeImage(target, image);
    }

    public static void writeHeatMap(Path target, List<FlightCard> cards) {
        // Row dimension of the heat map: airline.
        List<String> airlines = cards.stream()
                .map(FlightCard::airline)
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .distinct()
                .sorted()
                .toList();

        // Column dimension of the heat map: 3-hour departure time buckets across the day.
        String[] slots = {
                "00-03", "03-06", "06-09", "09-12",
                "12-15", "15-18", "18-21", "21-24"
        };

        Map<String, Map<Integer, List<BigDecimal>>> bucketMap = new LinkedHashMap<>();
        for (String airline : airlines) {
            bucketMap.put(airline, new LinkedHashMap<>());
            for (int slot = 0; slot < slots.length; slot++) {
                bucketMap.get(airline).put(slot, new ArrayList<>());
            }
        }

        for (FlightCard card : cards) {
            if (card.price() == null || card.price().compareTo(BigDecimal.ZERO) <= 0 || card.departureLocalTime().isEmpty()) {
                continue;
            }
            String airline = card.airline() == null || card.airline().isBlank() ? "Unknown" : card.airline();
            bucketMap.putIfAbsent(airline, new LinkedHashMap<>());
            for (int slot = 0; slot < slots.length; slot++) {
                bucketMap.get(airline).putIfAbsent(slot, new ArrayList<>());
            }
            int slotIndex = Math.min(card.departureLocalTime().get().getHour() / 3, slots.length - 1);
            bucketMap.get(airline).get(slotIndex).add(card.price());
        }

        List<String> rows = new ArrayList<>(bucketMap.keySet());

        BufferedImage image = new BufferedImage(1400, 850, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        configure(graphics);
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());

        graphics.setColor(new Color(19, 23, 23));
        graphics.setFont(new Font("Segoe UI", Font.BOLD, 28));
        graphics.drawString("Price Distribution Heat Map", 50, 60);
        graphics.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        graphics.setColor(new Color(92, 104, 115));
        graphics.drawString("Average ticket price by airline and departure time slot", 50, 92);

        int left = 220;
        int top = 150;
        int cellWidth = 120;
        int cellHeight = Math.max(50, 420 / Math.max(rows.size(), 1));

        BigDecimal maxValue = bucketMap.values().stream()
                .flatMap(map -> map.values().stream())
                .flatMap(List::stream)
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ONE);

        graphics.setFont(new Font("Segoe UI", Font.BOLD, 16));
        graphics.setColor(new Color(19, 23, 23));
        for (int column = 0; column < slots.length; column++) {
            graphics.drawString(slots[column], left + (column * cellWidth) + 18, top - 16);
        }

        for (int row = 0; row < rows.size(); row++) {
            String airline = rows.get(row);
            int y = top + (row * cellHeight);
            graphics.setColor(new Color(19, 23, 23));
            graphics.setFont(new Font("Segoe UI", Font.BOLD, 15));
            graphics.drawString(airline, 50, y + (cellHeight / 2));

            for (int column = 0; column < slots.length; column++) {
                List<BigDecimal> values = bucketMap.get(airline).get(column);
                // Cell metric: average price for [airline, time-slot].
                BigDecimal average = values.isEmpty()
                        ? BigDecimal.ZERO
                        : values.stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);

                float intensity = maxValue.compareTo(BigDecimal.ZERO) == 0
                        ? 0f
                        : average.divide(maxValue, 4, RoundingMode.HALF_UP).floatValue();

                Color heatColor = new Color(
                        clamp(255 - Math.round(intensity * 120)),
                        clamp(250 - Math.round(intensity * 140)),
                        clamp(240 - Math.round(intensity * 210))
                );

                int x = left + (column * cellWidth);
                graphics.setColor(heatColor);
                graphics.fillRect(x, y, cellWidth - 4, cellHeight - 4);
                graphics.setColor(new Color(189, 197, 193));
                graphics.setStroke(new BasicStroke(1f));
                graphics.drawRect(x, y, cellWidth - 4, cellHeight - 4);
                graphics.setColor(new Color(19, 23, 23));
                graphics.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                String label = average.compareTo(BigDecimal.ZERO) == 0 ? "-" : average.toPlainString() + " TL";
                graphics.drawString(label, x + 12, y + (cellHeight / 2));
            }
        }

        graphics.dispose();
        writeImage(target, image);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static void drawLegendItem(Graphics2D graphics, Color color, String label, int x) {
        graphics.setColor(color);
        graphics.fillRoundRect(x, 108, 18, 18, 6, 6);
        graphics.setColor(new Color(19, 23, 23));
        graphics.drawString(label, x + 28, 122);
    }

    private static void drawMetricBar(
            Graphics2D graphics,
            int x,
            int y,
            int width,
            BigDecimal maxValue,
            BigDecimal currentValue,
            Color color,
            String label
    ) {
        graphics.setColor(new Color(239, 243, 242));
        graphics.fillRoundRect(x, y, width, 14, 8, 8);

        int fillWidth = maxValue.compareTo(BigDecimal.ZERO) == 0
                ? 0
                : currentValue.multiply(BigDecimal.valueOf(width))
                .divide(maxValue, 0, RoundingMode.HALF_UP)
                .intValue();

        graphics.setColor(color);
        graphics.fillRoundRect(x, y, fillWidth, 14, 8, 8);
        graphics.setColor(new Color(19, 23, 23));
        graphics.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        graphics.drawString(label + ": " + currentValue.toPlainString() + " TL", x + width + 12, y + 12);
    }

    private static void configure(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private static void writeImage(Path target, BufferedImage image) {
        try {
            ImageIO.write(image, "png", target.toFile());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to create chart image: " + target, exception);
        }
    }
}
