package com.yourname.leetcodetracker.ui;

// This is one of the few files allowed to import javafx.* -- see the HARD
// RULE comment at the top of Problem.java. Everything this class touches
// below it (Problem's constructor and setters, TopicService) is plain
// Java with no idea JavaFX exists.

import com.yourname.leetcodetracker.model.Difficulty;
import com.yourname.leetcodetracker.model.Problem;
import com.yourname.leetcodetracker.model.Topic;
import com.yourname.leetcodetracker.service.TopicService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One modal dialog, used for BOTH adding and editing a problem. Which mode
 * it's in is decided entirely by whether the {@code existing} constructor
 * argument is present -- there's no separate AddProblemDialog /
 * EditProblemDialog class, because the two forms are identical except for
 * (a) whether the number field is editable and (b) whether fields start
 * blank or pre-filled. Two near-identical classes would just be the same
 * bug waiting to be fixed in only one of them.
 *
 * Validation strategy: this dialog does NOT re-implement Problem's
 * validation rules (positive number, non-blank title, at least one topic,
 * no future date...). It builds/mutates a real Problem using the exact
 * same constructor and setters the console app used, inside the Save
 * button's own event filter, and if THAT throws, the error message comes
 * straight from the model and the event is consumed so the dialog stays
 * open -- the GUI equivalent of the console's "loop until valid" input
 * helpers, reusing the one place the rules are actually defined instead
 * of duplicating them here.
 */
public class ProblemDialog extends Dialog<Problem> {

    private final TextField numberField = new TextField();
    private final TextField titleField = new TextField();
    private final ComboBox<Difficulty> difficultyCombo = new ComboBox<>(FXCollections.observableArrayList(Difficulty.values()));
    private final ListView<Topic> topicsList = new ListView<>();
    private final DatePicker dateSolvedPicker = new DatePicker(LocalDate.now());
    private final TextField timeComplexityField = new TextField();
    private final TextField spaceComplexityField = new TextField();
    private final CheckBox optimalPendingCheck = new CheckBox("Optimal solution still pending");
    private final CheckBox needsReviewCheck = new CheckBox("Needs review later");
    private final TextArea notesArea = new TextArea();
    private final TextField urlField = new TextField();
    private final Label errorLabel = new Label();

    private final Problem existing; // null for "add" mode

    public ProblemDialog(TopicService topicService, Problem existingProblem) {
        this.existing = existingProblem;
        boolean editing = existing != null;

        setTitle(editing ? "Edit Problem #" + existing.getNumber() : "Add Problem");

        List<Topic> topics = topicService.listTopics();
        topicsList.setItems(FXCollections.observableArrayList(topics));
        topicsList.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
        topicsList.setPrefHeight(140);

        // Difficulty shows its human-readable name, not the enum constant
        // (EASY) -- same "cell factory formats the display" pattern you'd
        // use for any enum-backed ComboBox.
        difficultyCombo.setCellFactory(column -> new ListCell<>() {
            @Override
            protected void updateItem(Difficulty item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getDisplayName());
            }
        });
        difficultyCombo.setButtonCell(difficultyCombo.getCellFactory().call(null));
        topicsList.setCellFactory(column -> new ListCell<>() {
            @Override
            protected void updateItem(Topic item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });

        if (editing) {
            // Mirrors Problem.java's own rule: `number` has no setter
            // because it's the entity's identity. Disabling this field is
            // the UI's way of enforcing the exact same rule the model
            // already enforces structurally -- the field literally cannot
            // be changed from here, not just "probably shouldn't be."
            numberField.setText(String.valueOf(existing.getNumber()));
            numberField.setDisable(true);
            titleField.setText(existing.getTitle());
            difficultyCombo.setValue(existing.getDifficulty());
            for (Topic t : existing.getTopics()) {
                int idx = topics.indexOf(t);
                if (idx >= 0) topicsList.getSelectionModel().select(idx);
            }
            dateSolvedPicker.setValue(existing.getDateSolved());
            timeComplexityField.setText(existing.getTimeComplexity());
            spaceComplexityField.setText(existing.getSpaceComplexity());
            optimalPendingCheck.setSelected(existing.isOptimalPending());
            needsReviewCheck.setSelected(existing.isNeedsReview());
            notesArea.setText(existing.getNotes());
            urlField.setText(existing.getUrl());
        } else {
            numberField.setPromptText("e.g. 1");
            titleField.setPromptText("e.g. Two Sum");
            timeComplexityField.setPromptText("e.g. O(n)");
            spaceComplexityField.setPromptText("e.g. O(1)");
        }

        notesArea.setPrefRowCount(3);
        notesArea.setWrapText(true);
        errorLabel.getStyleClass().add("dialog-error");
        errorLabel.setWrapText(true);
        errorLabel.setManaged(false);
        errorLabel.setVisible(false);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(15));
        int row = 0;
        grid.addRow(row++, new Label("Number:"), numberField);
        grid.addRow(row++, new Label("Title:"), titleField);
        grid.addRow(row++, new Label("Difficulty:"), difficultyCombo);
        grid.addRow(row++, new Label("Topics:"), topicsList);
        grid.addRow(row++, new Label("Date solved:"), dateSolvedPicker);
        grid.addRow(row++, new Label("Time complexity:"), timeComplexityField);
        grid.addRow(row++, new Label("Space complexity:"), spaceComplexityField);
        grid.add(optimalPendingCheck, 1, row++);
        grid.add(needsReviewCheck, 1, row++);
        grid.addRow(row++, new Label("Notes:"), notesArea);
        grid.addRow(row++, new Label("URL:"), urlField);
        grid.add(errorLabel, 1, row++);
        GridPane.setHgrow(titleField, Priority.ALWAYS);
        GridPane.setHgrow(topicsList, Priority.ALWAYS);

        getDialogPane().setContent(grid);

        ButtonType saveButtonType = new ButtonType("Save", ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        // This is the validation gate. addEventFilter on the Save button
        // runs BEFORE the dialog would otherwise close -- calling
        // event.consume() cancels that close, so an invalid form just
        // shows the error and stays open, exactly like a console prompt
        // re-asking instead of accepting garbage.
        Button saveButton = (Button) getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                buildOrUpdateProblem();
            } catch (IllegalArgumentException | NullPointerException e) {
                errorLabel.setText(e.getMessage() != null ? e.getMessage() : "Invalid input.");
                errorLabel.setManaged(true);
                errorLabel.setVisible(true);
                event.consume();
            }
        });

        setResultConverter(buttonType -> {
            if (buttonType == saveButtonType) {
                // Safe to call again: the event filter above already
                // proved this succeeds, and rebuilding here keeps this
                // dialog's only Problem-construction logic in one method.
                return buildOrUpdateProblem();
            }
            return null;
        });
    }

    /**
     * Builds a brand-new Problem (add mode) or mutates the existing one
     * via its setters (edit mode) -- deliberately mirroring how
     * ConsoleApp.addProblem()/updateProblem() worked: a fresh Problem is
     * constructed atomically for "add," and the existing instance's
     * setters (each re-validating) are used for "edit." Every validation
     * failure here is Problem's own, thrown from its real constructor or
     * setters -- this method invents no rules of its own.
     */
    private Problem buildOrUpdateProblem() {
        int number;
        try {
            number = Integer.parseInt(numberField.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Number must be a whole number.");
        }

        String title = titleField.getText();
        Difficulty difficulty = difficultyCombo.getValue();
        if (difficulty == null) {
            throw new IllegalArgumentException("Pick a difficulty.");
        }
        Set<Topic> selectedTopics = Set.copyOf(topicsList.getSelectionModel().getSelectedItems());
        if (selectedTopics.isEmpty()) {
            // Checked explicitly, and checked HERE -- before any setter below
            // runs -- rather than just letting existing.setTopics(...) throw
            // this same error further down. If we let the setter catch it,
            // setTitle/setDifficulty would already have mutated the real,
            // shared Problem object by the time setTopics complained,
            // leaving it HALF updated even though the whole save "failed."
            // Validating everything up front, before touching `existing` at
            // all, keeps edit mode just as atomic as add mode (which gets
            // this for free from Problem's constructor).
            throw new IllegalArgumentException("Pick at least one topic.");
        }
        LocalDate dateSolved = dateSolvedPicker.getValue();
        if (dateSolved == null) {
            throw new IllegalArgumentException("Pick a valid date.");
        }
        if (dateSolved.isAfter(LocalDate.now())) {
            // Same atomicity reasoning as the empty-topics check above:
            // pre-checked here, before any setter on `existing` runs, even
            // though Problem.setDateSolved enforces this exact rule itself.
            throw new IllegalArgumentException("Date solved cannot be in the future.");
        }
        boolean optimalPending = optimalPendingCheck.isSelected();
        boolean needsReview = needsReviewCheck.isSelected();
        String notes = notesArea.getText();
        String url = urlField.getText();
        String timeComplexity = timeComplexityField.getText();
        String spaceComplexity = spaceComplexityField.getText();

        if (existing != null) {
            existing.setTitle(title);
            existing.setDifficulty(difficulty);
            existing.setTopics(selectedTopics);
            existing.setDateSolved(dateSolved);
            existing.setTimeComplexity(timeComplexity);
            existing.setSpaceComplexity(spaceComplexity);
            existing.setOptimalPending(optimalPending);
            existing.setNeedsReview(needsReview);
            existing.setNotes(notes);
            existing.setUrl(url);
            return existing;
        }

        return new Problem(number, title, difficulty, selectedTopics, dateSolved,
                timeComplexity, spaceComplexity, optimalPending, needsReview, notes, url);
    }

    public static Optional<Problem> showAddDialog(TopicService topicService) {
        return new ProblemDialog(topicService, null).showAndWait();
    }

    public static Optional<Problem> showEditDialog(TopicService topicService, Problem problem) {
        return new ProblemDialog(topicService, problem).showAndWait();
    }
}
