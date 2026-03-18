package com.vedicastro.ui.views;

import com.vedicastro.model.NatalChart;
import com.vedicastro.storage.ChartRepository;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Lists previously saved charts and lets the user open or delete them.
 */
public class ChartsListView {

    private final VBox root;
    private final ChartRepository repo = new ChartRepository();
    private Consumer<NatalChart> onOpen;

    public ChartsListView() {
        root = new VBox(16);
        root.getStyleClass().add("form-container");
        root.setPadding(new Insets(40, 60, 40, 60));

        Label title = new Label("Saved Charts");
        title.getStyleClass().add("form-title");
        root.getChildren().add(title);

        refresh();
    }

    private void refresh() {
        root.getChildren().removeIf(n -> n != root.getChildren().get(0));

        List<ChartRepository.IndexEntry> entries = repo.listCharts();
        if (entries.isEmpty()) {
            Label empty = new Label("No charts saved yet. Calculate a chart to get started.");
            empty.getStyleClass().add("placeholder-subtitle");
            root.getChildren().add(empty);
            return;
        }

        for (ChartRepository.IndexEntry entry : entries) {
            HBox row = new HBox(12);
            row.getStyleClass().add("chart-list-row");
            row.setPadding(new Insets(12, 16, 12, 16));
            row.setAlignment(Pos.CENTER_LEFT);

            VBox info = new VBox(2);
            Label name = new Label(entry.name());
            name.getStyleClass().add("chart-list-name");
            Label date = new Label(entry.date());
            date.getStyleClass().add("chart-list-date");
            info.getChildren().addAll(name, date);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button openBtn = new Button("Open");
            openBtn.getStyleClass().add("secondary-button");
            openBtn.setOnAction(e -> openChart(entry.id()));

            Button deleteBtn = new Button("Delete");
            deleteBtn.getStyleClass().add("danger-button");
            deleteBtn.setOnAction(e -> deleteChart(entry.id(), row));

            row.getChildren().addAll(info, spacer, openBtn, deleteBtn);
            root.getChildren().add(row);
        }
    }

    private void openChart(String id) {
        Optional<NatalChart> chart = repo.load(id);
        chart.ifPresent(c -> { if (onOpen != null) onOpen.accept(c); });
    }

    private void deleteChart(String id, HBox row) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Delete this chart permanently?", ButtonType.YES, ButtonType.CANCEL);
        confirm.setTitle("Delete Chart");
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                repo.delete(id);
                root.getChildren().remove(row);
            }
        });
    }

    public void setOnOpen(Consumer<NatalChart> handler) { this.onOpen = handler; }
    public VBox getRoot() { return root; }
}
