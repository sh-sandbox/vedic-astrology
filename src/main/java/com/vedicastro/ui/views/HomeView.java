package com.vedicastro.ui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class HomeView {

    private final VBox root;
    private Runnable onNewChart;

    public HomeView() {
        root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(60));
        root.getStyleClass().add("home-view");

        Label appName = new Label("Vedic Astrology");
        appName.getStyleClass().add("home-app-name");

        Label tagline = new Label("Jyotish — The Science of Light");
        tagline.getStyleClass().add("home-tagline");

        Button newChartBtn = new Button("+ New Chart");
        newChartBtn.getStyleClass().add("primary-button");
        newChartBtn.setPrefWidth(200);
        newChartBtn.setPrefHeight(44);
        newChartBtn.setOnAction(e -> { if (onNewChart != null) onNewChart.run(); });

        root.getChildren().addAll(appName, tagline, newChartBtn);
    }

    public void setOnNewChart(Runnable handler) { this.onNewChart = handler; }
    public VBox getRoot() { return root; }
}
