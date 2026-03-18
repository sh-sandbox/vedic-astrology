package com.vedicastro.ui.views;

import com.vedicastro.engine.VedicAstrologyEngine;
import com.vedicastro.model.BirthData;
import com.vedicastro.model.NatalChart;
import com.vedicastro.service.GeocodingService;
import com.vedicastro.service.TimezoneService;
import com.vedicastro.storage.ChartRepository;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/**
 * Birth data entry form.
 * Geocodes the place name on-the-fly and auto-fills timezone.
 */
public class NewChartView {

    private final VBox root;
    private Consumer<NatalChart> onChartReady;

    // Form fields
    private final TextField nameField     = styledField("Full Name");
    private final DatePicker datePicker   = new DatePicker();
    private final ComboBox<Integer> hourBox   = new ComboBox<>();
    private final ComboBox<Integer> minuteBox = new ComboBox<>();
    private final ComboBox<String>  ampmBox   = new ComboBox<>();
    private final TextField locationField = styledField("City, Country");
    private final ListView<GeocodingService.GeoResult> suggestionList = new ListView<>();
    private final Label  tzLabel     = new Label("UTC offset: —");
    private final Label  latLonLabel = new Label("Lat/Lon: —");
    private final Label  errorLabel  = new Label();

    private final GeocodingService    geocoder   = new GeocodingService();
    private final VedicAstrologyEngine engine    = new VedicAstrologyEngine();
    private final ChartRepository      repo      = new ChartRepository();

    private double selectedLat = Double.NaN;
    private double selectedLon = Double.NaN;
    private double selectedUtc = Double.NaN;
    private String selectedLocation = "";

    public NewChartView() {
        root = new VBox(16);
        root.getStyleClass().add("form-container");
        root.setPadding(new Insets(40, 60, 40, 60));
        root.setMaxWidth(560);

        Label title = new Label("New Natal Chart");
        title.getStyleClass().add("form-title");

        buildForm();
        root.getChildren().add(0, title);
    }

    private void buildForm() {
        // Name
        root.getChildren().add(labeledField("Name", nameField));

        // Date
        datePicker.setPromptText("Date of Birth");
        datePicker.getStyleClass().add("form-datepicker");
        datePicker.setPrefWidth(Double.MAX_VALUE);
        root.getChildren().add(labeledField("Date of Birth", datePicker));

        // Time
        for (int h = 1; h <= 12; h++) hourBox.getItems().add(h);
        for (int m = 0; m < 60; m++)  minuteBox.getItems().add(m);
        ampmBox.getItems().addAll("AM", "PM");
        hourBox.setValue(12); minuteBox.setValue(0); ampmBox.setValue("AM");
        hourBox.getStyleClass().add("form-combo");
        minuteBox.getStyleClass().add("form-combo");
        ampmBox.getStyleClass().add("form-combo");
        minuteBox.setConverter(twoDigitConverter());

        HBox timeRow = new HBox(8, hourBox, new Label(":"), minuteBox, ampmBox);
        timeRow.setAlignment(Pos.CENTER_LEFT);
        root.getChildren().add(labeledField("Time of Birth", timeRow));

        // Location + suggestions
        suggestionList.getStyleClass().add("suggestion-list");
        suggestionList.setPrefHeight(120);
        suggestionList.setVisible(false);
        suggestionList.setManaged(false);
        suggestionList.setCellFactory(lv -> new SuggestionCell());

        locationField.textProperty().addListener((obs, o, n) -> onLocationTyped(n));
        suggestionList.setOnMouseClicked(e -> onSuggestionSelected());

        VBox locationBox = new VBox(4, locationField, suggestionList, latLonLabel, tzLabel);
        root.getChildren().add(labeledField("Place of Birth", locationBox));

        // Error
        errorLabel.getStyleClass().add("form-error");
        errorLabel.setVisible(false);
        errorLabel.setWrapText(true);
        root.getChildren().add(errorLabel);

        // Buttons
        Button calcBtn = new Button("Calculate Chart");
        calcBtn.getStyleClass().add("primary-button");
        calcBtn.setPrefWidth(200);
        calcBtn.setOnAction(e -> calculate());

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("secondary-button");
        clearBtn.setOnAction(e -> clearForm());

        HBox btnRow = new HBox(12, calcBtn, clearBtn);
        btnRow.setAlignment(Pos.CENTER_LEFT);
        root.getChildren().add(btnRow);
    }

    // ---- Geocoding ----

    private Thread geocodeThread;

    private void onLocationTyped(String query) {
        hideSuggestions();
        if (query.length() < 3) return;
        if (geocodeThread != null) geocodeThread.interrupt();
        geocodeThread = Thread.ofVirtual().start(() -> {
            try {
                Thread.sleep(400); // debounce
                List<GeocodingService.GeoResult> results = geocoder.search(query);
                Platform.runLater(() -> showSuggestions(results));
            } catch (InterruptedException ignored) {}
        });
    }

    private void showSuggestions(List<GeocodingService.GeoResult> results) {
        suggestionList.getItems().setAll(results);
        boolean show = !results.isEmpty();
        suggestionList.setVisible(show);
        suggestionList.setManaged(show);
    }

    private void hideSuggestions() {
        suggestionList.setVisible(false);
        suggestionList.setManaged(false);
    }

    private void onSuggestionSelected() {
        GeocodingService.GeoResult sel = suggestionList.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        selectedLat = sel.lat();
        selectedLon = sel.lon();
        selectedLocation = sel.displayName();
        locationField.setText(sel.displayName());
        latLonLabel.setText("%.4f°N, %.4f°E".formatted(sel.lat(), sel.lon()));
        hideSuggestions();

        // Resolve timezone in background
        Thread.ofVirtual().start(() -> {
            LocalDate date = datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now();
            LocalTime time = currentTime();
            double utc = TimezoneService.utcOffsetAt(sel.lat(), sel.lon(), date, time);
            String zone = TimezoneService.zoneIdName(sel.lat(), sel.lon()).orElse("Unknown");
            Platform.runLater(() -> {
                selectedUtc = utc;
                String sign = utc >= 0 ? "+" : "";
                tzLabel.setText("Timezone: %s (UTC%s%.1f)".formatted(zone, sign, utc));
            });
        });
    }

    // ---- Calculate ----

    private void calculate() {
        clearError();
        try {
            String name = nameField.getText().trim();
            if (name.isBlank()) throw new IllegalArgumentException("Name is required.");

            LocalDate date = datePicker.getValue();
            if (date == null) throw new IllegalArgumentException("Date of birth is required.");

            LocalTime time = currentTime();

            if (Double.isNaN(selectedLat)) {
                throw new IllegalArgumentException(
                    "Please select a location from the suggestions list.");
            }
            if (Double.isNaN(selectedUtc)) selectedUtc = 0;

            BirthData bd = new BirthData(name, date, time,
                selectedLocation.isEmpty() ? locationField.getText() : selectedLocation,
                selectedLat, selectedLon, selectedUtc);

            NatalChart chart = engine.calculateNatal(bd);
            repo.save(chart);

            if (onChartReady != null) onChartReady.accept(chart);

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private LocalTime currentTime() {
        int h = hourBox.getValue();
        int m = minuteBox.getValue();
        String ap = ampmBox.getValue();
        if ("PM".equals(ap) && h != 12) h += 12;
        if ("AM".equals(ap) && h == 12) h = 0;
        return LocalTime.of(h, m);
    }

    private void clearForm() {
        nameField.clear();
        datePicker.setValue(null);
        hourBox.setValue(12); minuteBox.setValue(0); ampmBox.setValue("AM");
        locationField.clear();
        selectedLat = Double.NaN; selectedLon = Double.NaN; selectedUtc = Double.NaN;
        latLonLabel.setText("Lat/Lon: —");
        tzLabel.setText("UTC offset: —");
        clearError();
        hideSuggestions();
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
    }

    // ---- Helpers ----

    public void setOnChartReady(Consumer<NatalChart> handler) {
        this.onChartReady = handler;
    }

    public VBox getRoot() { return root; }

    private static TextField styledField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.getStyleClass().add("form-field");
        return tf;
    }

    private static VBox labeledField(String label, javafx.scene.Node field) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("form-label");
        VBox box = new VBox(4, lbl, field);
        return box;
    }

    private static StringConverter<Integer> twoDigitConverter() {
        return new StringConverter<>() {
            public String toString(Integer v) { return v == null ? "" : "%02d".formatted(v); }
            public Integer fromString(String s) {
                try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
            }
        };
    }

    /** List cell for geocoding results. */
    private static class SuggestionCell extends ListCell<GeocodingService.GeoResult> {
        @Override
        protected void updateItem(GeocodingService.GeoResult item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
            } else {
                // Truncate long display names for readability
                String name = item.displayName();
                if (name.length() > 80) name = name.substring(0, 77) + "…";
                setText(name);
            }
        }
    }
}
