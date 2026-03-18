package com.vedicastro.ui.views;

import com.vedicastro.engine.DashaCalculator;
import com.vedicastro.model.*;
import com.vedicastro.ui.views.chart.NorthIndianChart;
import com.vedicastro.ui.views.chart.SouthIndianChart;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.List;

/**
 * Displays a NatalChart with:
 *  - North / South Indian toggle
 *  - Planet position table
 *  - Vimshottari dasha table
 */
public class ChartView {

    private final BorderPane root;
    private final StackPane  chartHolder = new StackPane();
    private NorthIndianChart northChart;
    private SouthIndianChart southChart;
    private boolean showingNorth = true;
    private NatalChart chart;

    public ChartView() {
        root = new BorderPane();
        root.getStyleClass().add("chart-view");
    }

    public void setChart(NatalChart chart) {
        this.chart = chart;
        buildLayout();
    }

    private void buildLayout() {
        // ---- Top bar: chart name + toggle ----
        Label nameLabel = new Label(chart.getBirthData().name());
        nameLabel.getStyleClass().add("chart-name-label");

        ToggleButton northBtn = new ToggleButton("North Indian");
        ToggleButton southBtn = new ToggleButton("South Indian");
        northBtn.setSelected(true);
        ToggleGroup tg = new ToggleGroup();
        northBtn.setToggleGroup(tg);
        southBtn.setToggleGroup(tg);
        northBtn.getStyleClass().add("toggle-btn");
        southBtn.getStyleClass().add("toggle-btn");

        northBtn.setOnAction(e -> { showingNorth = true;  updateChartDisplay(); });
        southBtn.setOnAction(e -> { showingNorth = false; updateChartDisplay(); });

        HBox topBar = new HBox(16, nameLabel, Spacer(), northBtn, southBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("chart-topbar");
        topBar.setPadding(new Insets(12, 20, 12, 20));

        // ---- Chart canvas area ----
        double chartSize = 480;
        northChart = new NorthIndianChart(chartSize);
        southChart = new SouthIndianChart(chartSize);
        northChart.setChart(chart);
        southChart.setChart(chart);

        chartHolder.getChildren().setAll(northChart);
        chartHolder.getStyleClass().add("chart-holder");
        chartHolder.setPadding(new Insets(20));

        // Make chart resize with window
        chartHolder.widthProperty().addListener((obs, o, n) -> resizeCharts(n.doubleValue()));
        chartHolder.heightProperty().addListener((obs, o, n) -> resizeCharts(n.doubleValue()));

        // ---- Right panel: tables ----
        VBox rightPanel = new VBox(16);
        rightPanel.setPrefWidth(300);
        rightPanel.setPadding(new Insets(16));
        rightPanel.getStyleClass().add("chart-panel");
        rightPanel.getChildren().addAll(buildPlanetTable(), buildDashaPanel());

        ScrollPane rightScroll = new ScrollPane(rightPanel);
        rightScroll.setFitToWidth(true);
        rightScroll.getStyleClass().add("chart-scroll");
        rightScroll.setPrefWidth(320);

        SplitPane split = new SplitPane(chartHolder, rightScroll);
        split.setDividerPositions(0.62);
        split.getStyleClass().add("chart-split");

        root.setTop(topBar);
        root.setCenter(split);
    }

    // ---- Planet position table ----

    private Node buildPlanetTable() {
        Label title = new Label("Planetary Positions");
        title.getStyleClass().add("panel-title");

        TableView<PlanetPosition> table = new TableView<>();
        table.getStyleClass().add("planet-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(280);

        TableColumn<PlanetPosition, String> planetCol = new TableColumn<>("Planet");
        planetCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
            c.getValue().planet().fullName));

        TableColumn<PlanetPosition, String> signCol = new TableColumn<>("Rashi");
        signCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
            c.getValue().rashi().sanskrit));

        TableColumn<PlanetPosition, String> degCol = new TableColumn<>("Degrees");
        degCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
            c.getValue().formattedDegrees()));

        TableColumn<PlanetPosition, String> houseCol = new TableColumn<>("Bhava");
        houseCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
            String.valueOf(c.getValue().house())));

        //noinspection unchecked
        table.getColumns().addAll(planetCol, signCol, degCol, houseCol);
        table.getItems().addAll(chart.getPlanets());

        // Colour retrograde rows
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(PlanetPosition item, boolean empty) {
                super.updateItem(item, empty);
                if (!empty && item != null && item.isRetrograde()) {
                    setStyle("-fx-text-fill: #FF8C42;");
                } else {
                    setStyle("");
                }
            }
        });

        VBox box = new VBox(6, title, table);
        return box;
    }

    // ---- Dasha panel ----

    private Node buildDashaPanel() {
        Label title = new Label("Vimshottari Dasha");
        title.getStyleClass().add("panel-title");

        PlanetPosition moon = chart.getPosition(Planet.MOON);
        if (moon == null) return new VBox(title);

        List<DashaCalculator.DashaPeriod> dashas = DashaCalculator.computeDashas(
            moon.siderealLon(), chart.getBirthData().date(), chart.getBirthData().julianDay());

        VBox list = new VBox(4);
        for (DashaCalculator.DashaPeriod d : dashas) {
            HBox row = new HBox(8);
            row.setPadding(new Insets(6, 8, 6, 8));
            row.getStyleClass().add(d.isCurrent() ? "dasha-row-active" : "dasha-row");

            Label lord  = new Label(d.lord().fullName);
            lord.getStyleClass().add(d.isCurrent() ? "dasha-lord-active" : "dasha-lord");
            lord.setPrefWidth(90);

            Label years = new Label(d.start().getYear() + "–" + d.end().getYear());
            years.getStyleClass().add("dasha-years");

            // Antardasha (current period only)
            if (d.isCurrent()) {
                int lordIdx = DashaCalculator.lordIndex(d.lord());
                List<DashaCalculator.DashaPeriod> antars =
                    DashaCalculator.computeAntardashas(d, lordIdx);
                DashaCalculator.DashaPeriod curAntar = antars.stream()
                    .filter(DashaCalculator.DashaPeriod::isCurrent)
                    .findFirst().orElse(null);

                String antarStr = curAntar != null
                    ? " / " + curAntar.sublord().abbr : "";
                Label label = new Label(d.lord().fullName + antarStr + " \u2605");
                label.getStyleClass().add("dasha-lord-active");
                row.getChildren().addAll(label, Spacer(), years);
            } else {
                row.getChildren().addAll(lord, Spacer(), years);
            }

            list.getChildren().add(row);
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(220);
        scroll.getStyleClass().add("dasha-scroll");

        return new VBox(6, title, scroll);
    }

    // ---- Helpers ----

    private void updateChartDisplay() {
        chartHolder.getChildren().setAll(showingNorth ? northChart : southChart);
    }

    private void resizeCharts(double containerSize) {
        double size = Math.max(200, containerSize - 40);
        northChart.resize(size);
        southChart.resize(size);
    }

    public BorderPane getRoot() { return root; }

    /** Utility spacer node. */
    private static Region Spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
