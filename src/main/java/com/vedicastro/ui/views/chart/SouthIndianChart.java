package com.vedicastro.ui.views.chart;

import com.vedicastro.model.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.List;

/**
 * South Indian grid chart renderer.
 *
 * Signs are FIXED in their grid positions (Aries always top-col-1).
 * House numbers rotate based on the Lagna.
 *
 * Sign → grid cell (row, col):
 *   Aries(1)→(0,1)  Taurus(2)→(0,2)  Gemini(3)→(0,3)
 *   Pisces(12)→(0,0)  Cancer(4)→(1,3)
 *   Aquarius(11)→(1,0)            Leo(5)→(2,3)
 *   Capricorn(10)→(2,0)           Virgo(6)→(3,3)
 *   Sagittarius(9)→(3,0) Scorpio(8)→(3,1) Libra(7)→(3,2)
 */
public class SouthIndianChart extends Canvas {

    // Grid cell [row][col] → Rashi number (1-12), 0 = centre
    private static final int[][] SIGN_GRID = {
        {12,  1,  2,  3},
        {11,  0,  0,  4},
        {10,  0,  0,  5},
        { 9,  8,  7,  6}
    };

    private static final Color BG_COLOR     = Color.web("#0E1628");
    private static final Color GRID_COLOR   = Color.web("#2A3E6A");
    private static final Color LAGNA_COLOR  = Color.web("#1E3370");
    private static final Color SIGN_COLOR   = Color.web("#D4AF37");
    private static final Color HOUSE_COLOR  = Color.web("#4A5980");
    private static final Color PLANET_COLOR = Color.web("#E8D5A3");
    private static final Color RETRO_COLOR  = Color.web("#FF6B35");
    private static final Color CENTER_BG    = Color.web("#111C35");
    private static final Color CENTER_TEXT  = Color.web("#6A80AA");

    private NatalChart chart;

    public SouthIndianChart(double size) {
        super(size, size);
    }

    public void setChart(NatalChart chart) {
        this.chart = chart;
        draw();
    }

    private void draw() {
        double w    = getWidth();
        double h    = getHeight();
        double cell = w / 4.0;
        GraphicsContext gc = getGraphicsContext2D();

        gc.setFill(BG_COLOR);
        gc.fillRect(0, 0, w, h);

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                int signNum = SIGN_GRID[row][col];
                double x = col * cell;
                double y = row * cell;

                if (signNum == 0) {
                    if (row == 1 && col == 1) drawCenterInfo(gc, x, y, cell * 2);
                    continue;
                }

                drawSignCell(gc, x, y, cell, signNum);
            }
        }

        gc.setStroke(GRID_COLOR);
        gc.setLineWidth(2);
        gc.strokeRect(1, 1, w - 2, h - 2);
    }

    private void drawSignCell(GraphicsContext gc, double x, double y, double size, int signNum) {
        Rashi rashi   = Rashi.fromNumber(signNum);
        boolean isLagna = chart != null && chart.getLagna() == rashi;
        int houseNum  = chart == null ? 0 : houseForSign(signNum);

        gc.setFill(isLagna ? LAGNA_COLOR : BG_COLOR);
        gc.fillRect(x, y, size, size);

        gc.setStroke(GRID_COLOR);
        gc.setLineWidth(1);
        gc.strokeRect(x, y, size, size);

        // Sign name (top-centre)
        gc.setFill(SIGN_COLOR);
        gc.setFont(Font.font("SF Pro Display", FontWeight.BOLD, size * 0.13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(rashi.abbr, x + size / 2, y + size * 0.20);

        // House number (top-right corner, small)
        if (houseNum > 0) {
            gc.setFill(HOUSE_COLOR);
            gc.setFont(Font.font("SF Pro Display", size * 0.10));
            gc.setTextAlign(TextAlignment.RIGHT);
            gc.fillText(String.valueOf(houseNum), x + size - 5, y + size * 0.18);
        }

        // Planets
        if (chart != null) {
            List<PlanetPosition> planets = planetsInSign(rashi);
            gc.setFont(Font.font("SF Pro Display", size * 0.115));
            double lineH = size * 0.14;
            double startY = y + size * 0.42;
            for (int i = 0; i < planets.size() && i < 5; i++) {
                PlanetPosition p = planets.get(i);
                gc.setFill(p.isRetrograde() ? RETRO_COLOR : PLANET_COLOR);
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText(p.chartLabel(), x + size / 2, startY + i * lineH);
            }
        }

        // Lagna diagonal marker (top-left triangle)
        if (isLagna) {
            gc.setFill(Color.web("#FF6B35", 0.3));
            gc.fillPolygon(
                new double[]{x, x + size * 0.35, x},
                new double[]{y, y, y + size * 0.35},
                3
            );
            gc.setFill(Color.web("#FF6B35"));
            gc.setFont(Font.font("SF Pro Display", FontWeight.BOLD, size * 0.10));
            gc.setTextAlign(TextAlignment.LEFT);
            gc.fillText("L", x + 3, y + size * 0.14);
        }
    }

    private void drawCenterInfo(GraphicsContext gc, double x, double y, double size) {
        gc.setFill(CENTER_BG);
        gc.fillRect(x, y, size, size);
        gc.setStroke(GRID_COLOR);
        gc.setLineWidth(1);
        gc.strokeRect(x, y, size, size);

        if (chart == null) return;

        double cx = x + size / 2;
        gc.setTextAlign(TextAlignment.CENTER);

        gc.setFill(SIGN_COLOR);
        gc.setFont(Font.font("SF Pro Display", FontWeight.BOLD, size * 0.09));
        String name = chart.getBirthData().name();
        if (name.length() > 18) name = name.substring(0, 15) + "…";
        gc.fillText(name, cx, y + size * 0.22);

        gc.setFill(CENTER_TEXT);
        gc.setFont(Font.font("SF Pro Display", size * 0.075));
        gc.fillText(chart.getBirthData().date().toString(), cx, y + size * 0.36);
        gc.fillText(chart.getBirthData().locationName().length() > 22
            ? chart.getBirthData().locationName().substring(0, 19) + "…"
            : chart.getBirthData().locationName(), cx, y + size * 0.50);
        gc.fillText("Lagna: " + chart.getLagna().sanskrit, cx, y + size * 0.64);
        gc.fillText("Ayanamsa: " + chart.formattedAyanamsa(), cx, y + size * 0.77);
    }

    private int houseForSign(int signNum) {
        if (chart == null) return 0;
        int lagnaSign = chart.getLagna().number;
        return ((signNum - lagnaSign + 12) % 12) + 1;
    }

    private List<PlanetPosition> planetsInSign(Rashi rashi) {
        return chart.getPlanets().stream()
            .filter(p -> p.rashi() == rashi)
            .toList();
    }

    public void resize(double size) {
        setWidth(size);
        setHeight(size);
        draw();
    }
}
