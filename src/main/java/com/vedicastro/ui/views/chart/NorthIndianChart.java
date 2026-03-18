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
 * North Indian diamond-grid chart renderer.
 *
 * The 4×4 grid has 12 house cells around the border; the centre 2×2 is used
 * for chart metadata.  House 1 (Lagna) is always at grid position (row=0, col=1).
 *
 * House → grid cell mapping (row, col):
 *   1→(0,1)  2→(0,2)  3→(0,3)  4→(1,3)  5→(2,3)  6→(3,3)
 *   7→(3,2)  8→(3,1)  9→(3,0) 10→(2,0) 11→(1,0) 12→(0,0)
 */
public class NorthIndianChart extends Canvas {

    // Grid cell [row][col] → house number (0 = centre cell)
    private static final int[][] GRID = {
        {12,  1,  2,  3},
        {11,  0,  0,  4},
        {10,  0,  0,  5},
        { 9,  8,  7,  6}
    };

    // Palette
    private static final Color BG_COLOR      = Color.web("#0E1628");
    private static final Color GRID_COLOR    = Color.web("#2A3E6A");
    private static final Color LAGNA_COLOR   = Color.web("#1E3370");
    private static final Color SIGN_COLOR    = Color.web("#D4AF37");
    private static final Color PLANET_COLOR  = Color.web("#E8D5A3");
    private static final Color RETRO_COLOR   = Color.web("#FF6B35");
    private static final Color CENTER_BG     = Color.web("#111C35");
    private static final Color CENTER_TEXT   = Color.web("#6A80AA");

    private NatalChart chart;

    public NorthIndianChart(double size) {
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

        // Background
        gc.setFill(BG_COLOR);
        gc.fillRect(0, 0, w, h);

        // Draw each grid cell
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                int houseNum = GRID[row][col];
                double x = col * cell;
                double y = row * cell;

                if (houseNum == 0) {
                    // Centre cell
                    if (row == 1 && col == 1) drawCenterInfo(gc, x, y, cell * 2);
                    continue;
                }

                drawHouseCell(gc, x, y, cell, houseNum, row == 0 && col == 1);
            }
        }

        // Outer border
        gc.setStroke(GRID_COLOR);
        gc.setLineWidth(2);
        gc.strokeRect(1, 1, w - 2, h - 2);
    }

    private void drawHouseCell(GraphicsContext gc, double x, double y, double size,
                                int houseNum, boolean isLagna) {
        // Cell background
        gc.setFill(isLagna ? LAGNA_COLOR : BG_COLOR);
        gc.fillRect(x, y, size, size);

        // Cell border
        gc.setStroke(GRID_COLOR);
        gc.setLineWidth(1);
        gc.strokeRect(x, y, size, size);

        if (chart == null) return;

        // Determine the sign (rashi) in this house
        Rashi sign = rashiInHouse(houseNum);

        // Sign number in top-left corner
        gc.setFill(SIGN_COLOR);
        gc.setFont(Font.font("SF Pro Display", FontWeight.BOLD, size * 0.14));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.fillText(String.valueOf(sign.number), x + 6, y + size * 0.18);

        // Sign abbreviation (small)
        gc.setFont(Font.font("SF Pro Display", size * 0.10));
        gc.setFill(SIGN_COLOR.deriveColor(0, 1, 0.7, 1));
        gc.fillText(sign.abbr, x + 6, y + size * 0.30);

        // Planets in this house
        List<PlanetPosition> planets = chart.planetsInHouse(houseNum);
        gc.setFont(Font.font("SF Pro Display", FontWeight.NORMAL, size * 0.12));
        double lineH = size * 0.14;
        double startY = y + size * 0.45;

        for (int i = 0; i < planets.size() && i < 5; i++) {
            PlanetPosition p = planets.get(i);
            gc.setFill(p.isRetrograde() ? RETRO_COLOR : PLANET_COLOR);
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText(p.chartLabel(), x + size / 2, startY + i * lineH);
        }

        // Lagna indicator
        if (isLagna) {
            gc.setStroke(Color.web("#FF6B35"));
            gc.setLineWidth(2);
            gc.strokeLine(x + 2, y + size - 2, x + size - 2, y + size - 2);
        }
    }

    private void drawCenterInfo(GraphicsContext gc, double x, double y, double size) {
        gc.setFill(CENTER_BG);
        gc.fillRect(x, y, size, size);
        gc.setStroke(GRID_COLOR);
        gc.setLineWidth(1);
        gc.strokeRect(x, y, size, size);

        if (chart == null) return;

        gc.setTextAlign(TextAlignment.CENTER);
        double cx = x + size / 2;

        gc.setFill(SIGN_COLOR);
        gc.setFont(Font.font("SF Pro Display", FontWeight.BOLD, size * 0.095));
        String name = chart.getBirthData().name();
        if (name.length() > 16) name = name.substring(0, 14) + "…";
        gc.fillText(name, cx, y + size * 0.22);

        gc.setFill(CENTER_TEXT);
        gc.setFont(Font.font("SF Pro Display", size * 0.080));
        gc.fillText(chart.getBirthData().date().toString(), cx, y + size * 0.37);

        gc.setFont(Font.font("SF Pro Display", size * 0.075));
        gc.fillText("Lagna: " + chart.getLagna().sanskrit, cx, y + size * 0.52);
        gc.fillText("Ayanamsa: " + chart.formattedAyanamsa(), cx, y + size * 0.65);
    }

    private Rashi rashiInHouse(int house) {
        if (chart == null) return Rashi.MESHA;
        int lagnaSignNum = chart.getLagna().number;
        int signNum = ((lagnaSignNum - 1 + house - 1) % 12) + 1;
        return Rashi.fromNumber(signNum);
    }

    public void resize(double size) {
        setWidth(size);
        setHeight(size);
        draw();
    }
}
