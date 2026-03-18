package com.vedicastro.ui;

import com.vedicastro.model.NatalChart;
import com.vedicastro.ui.views.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Main application window.
 * Sidebar navigation swaps views into the centre content area.
 */
public class MainWindow {

    private final Stage     stage;
    private final BorderPane root;
    private final StackPane  contentArea = new StackPane();

    // Cached view instances (lazy init)
    private NewChartView    newChartView;
    private ChartsListView  chartsListView;
    private ChartView       currentChartView;

    public MainWindow(Stage stage) {
        this.stage = stage;
        this.root  = new BorderPane();
        buildLayout();
        configureStage();
    }

    private void buildLayout() {
        root.getStyleClass().add("root-pane");
        root.setTop(buildTopBar());
        root.setLeft(buildSidebar());
        root.setCenter(contentArea);
        contentArea.getStyleClass().add("content-area");

        navigateTo("Home");
    }

    // ---- Top bar ----

    private HBox buildTopBar() {
        HBox bar = new HBox();
        bar.getStyleClass().add("top-bar");
        bar.setPrefHeight(28);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 16, 0, 16));
        Label lbl = new Label("Vedic Astrology");
        lbl.getStyleClass().add("app-title");
        bar.getChildren().add(lbl);
        return bar;
    }

    // ---- Sidebar ----

    private VBox buildSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(190);
        sidebar.setPadding(new Insets(16, 8, 16, 8));

        Label section = new Label("NAVIGATION");
        section.getStyleClass().add("nav-section-label");
        sidebar.getChildren().add(section);
        sidebar.getChildren().add(gap(8));

        String[] navItems = {"Home", "New Chart", "Charts", "Transits", "Dashas", "Settings"};
        for (String item : navItems) {
            if (item.equals("Settings")) {
                Region spacer = new Region();
                VBox.setVgrow(spacer, Priority.ALWAYS);
                sidebar.getChildren().add(spacer);
            }
            sidebar.getChildren().add(buildNavButton(item));
        }
        return sidebar;
    }

    private Button buildNavButton(String name) {
        Button btn = new Button(name);
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setOnAction(e -> navigateTo(name));
        return btn;
    }

    // ---- Navigation ----

    void navigateTo(String name) {
        Node view = switch (name) {
            case "Home"       -> buildHomeView();
            case "New Chart"  -> getNewChartView();
            case "Charts"     -> getChartsListView();
            case "Transits"   -> placeholder("Transits");
            case "Dashas"     -> placeholder("Dashas");
            case "Settings"   -> placeholder("Settings");
            default           -> placeholder(name);
        };

        contentArea.getChildren().setAll(view);
        updateActiveNav(name);
    }

    void showChart(NatalChart chart) {
        currentChartView = new ChartView();
        currentChartView.setChart(chart);
        contentArea.getChildren().setAll(currentChartView.getRoot());
        updateActiveNav("Charts");
    }

    private void updateActiveNav(String name) {
        root.getLeft().lookupAll(".nav-button").forEach(node -> {
            if (node instanceof Button btn) {
                btn.getStyleClass().remove("nav-button-active");
                if (btn.getText().equals(name)) btn.getStyleClass().add("nav-button-active");
            }
        });
    }

    // ---- View builders ----

    private Node buildHomeView() {
        HomeView home = new HomeView();
        home.setOnNewChart(() -> navigateTo("New Chart"));
        return home.getRoot();
    }

    private Node getNewChartView() {
        if (newChartView == null) {
            newChartView = new NewChartView();
            newChartView.setOnChartReady(this::showChart);
        }
        return newChartView.getRoot();
    }

    private Node getChartsListView() {
        chartsListView = new ChartsListView(); // refresh on each visit
        chartsListView.setOnOpen(this::showChart);
        return chartsListView.getRoot();
    }

    private Node placeholder(String name) {
        VBox box = new VBox(12);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("placeholder-view");
        Label lbl = new Label(name);
        lbl.getStyleClass().add("placeholder-title");
        Label sub = new Label("Coming soon");
        sub.getStyleClass().add("placeholder-subtitle");
        box.getChildren().addAll(lbl, sub);
        return box;
    }

    // ---- Stage ----

    private void configureStage() {
        Scene scene = new Scene(root, 1200, 760);
        scene.getStylesheets().add(
            getClass().getResource("/styles/app.css").toExternalForm());
        scene.setFill(Color.TRANSPARENT);

        stage.setTitle("VedicAstro");
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        stage.setScene(scene);
    }

    public void show() { stage.show(); }

    private static Region gap(double h) {
        Region r = new Region();
        r.setPrefHeight(h);
        return r;
    }
}
