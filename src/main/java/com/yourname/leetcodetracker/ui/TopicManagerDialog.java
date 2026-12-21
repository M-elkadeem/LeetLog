package com.yourname.leetcodetracker.ui;

import com.yourname.leetcodetracker.model.Topic;
import com.yourname.leetcodetracker.service.TopicInUseException;
import com.yourname.leetcodetracker.service.TopicService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * A separate Stage rather than a Dialog<T>, because unlike ProblemDialog
 * this one isn't "fill in a form, get one result back" -- it performs
 * several independent operations (add, rename, delete) in a loop while
 * staying open, closer to a little standalone screen than a single
 * question-and-answer form. Modality.APPLICATION_MODAL blocks the main
 * window while it's open, same practical effect as a Dialog, just a
 * different JavaFX class for a different shape of interaction.
 */
public class TopicManagerDialog {

    private final TopicService topicService;
    private final Stage stage = new Stage();
    private final ListView<Topic> topicListView = new ListView<>();

    public TopicManagerDialog(TopicService topicService) {
        this.topicService = topicService;

        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Manage Topics");

        refreshList();

        Button addButton = new Button("Add");
        addButton.setOnAction(e -> onAdd());

        Button renameButton = new Button("Rename");
        renameButton.setOnAction(e -> onRename());

        Button deleteButton = new Button("Delete");
        deleteButton.setOnAction(e -> onDelete());

        Button closeButton = new Button("Close");
        closeButton.setOnAction(e -> stage.close());

        HBox buttons = new HBox(8, addButton, renameButton, deleteButton, closeButton);
        buttons.setPadding(new Insets(10));

        BorderPane root = new BorderPane();
        root.setCenter(topicListView);
        root.setBottom(buttons);
        root.setPadding(new Insets(10));

        stage.setScene(new Scene(root, 320, 420));
    }

    private void refreshList() {
        ObservableList<Topic> items = FXCollections.observableArrayList(topicService.listTopics());
        topicListView.setItems(items);
        topicListView.setCellFactory(column -> new ListCell<>() {
            @Override
            protected void updateItem(Topic item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
    }

    private void onAdd() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText(null);
        dialog.setContentText("New topic name:");
        Optional<String> name = dialog.showAndWait();
        name.ifPresent(n -> {
            try {
                topicService.addTopic(n);
                refreshList();
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });
    }

    private void onRename() {
        Topic selected = topicListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a topic to rename first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog(selected.getName());
        dialog.setHeaderText(null);
        dialog.setContentText("New name for '" + selected.getName() + "':");
        Optional<String> newName = dialog.showAndWait();
        newName.ifPresent(n -> {
            try {
                topicService.renameTopic(selected.getName(), n);
                refreshList();
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });
    }

    private void onDelete() {
        Topic selected = topicListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a topic to delete first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete topic '" + selected.getName() + "'?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            try {
                // TopicService blocks this with TopicInUseException if any
                // problem still references the topic -- same rule, same
                // exception type, as the console version. The GUI's only
                // job here is to show it instead of print it.
                topicService.deleteTopic(selected.getName());
                refreshList();
            } catch (TopicInUseException e) {
                showError(e.getMessage());
            }
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    /** Blocks until the window is closed, then the caller can refresh. */
    public void showAndWait() {
        stage.showAndWait();
    }
}
