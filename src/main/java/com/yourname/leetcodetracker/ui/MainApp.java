package com.yourname.leetcodetracker.ui;

// Entry point for phase 2. This replaces app/ConsoleApp.java entirely --
// same repositories, same services underneath, just a different front end
// talking to them. Nothing in model/, repository/, service/ or metadata/
// changed to make this possible; that's the payoff of the layering the
// plan insisted on from day one.

import com.yourname.leetcodetracker.model.Difficulty;
import com.yourname.leetcodetracker.model.Problem;
import com.yourname.leetcodetracker.model.Topic;
import com.yourname.leetcodetracker.repository.JsonDataStore;
import com.yourname.leetcodetracker.repository.JsonProblemRepository;
import com.yourname.leetcodetracker.repository.JsonTopicRepository;
import com.yourname.leetcodetracker.repository.ProblemRepository;
import com.yourname.leetcodetracker.repository.TopicRepository;
import com.yourname.leetcodetracker.service.DuplicateProblemException;
import com.yourname.leetcodetracker.service.ProblemService;
import com.yourname.leetcodetracker.service.Statistics;
import com.yourname.leetcodetracker.service.TopicService;
import javafx.application.Application;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class MainApp extends Application {

    // Same storage wiring ConsoleApp used -- one shared JsonDataStore
    // backing both repositories, same file.
    private final JsonDataStore store = new JsonDataStore(Path.of("problems.json"));
    private final ProblemRepository problemRepository = new JsonProblemRepository(store);
    private final TopicRepository topicRepository = new JsonTopicRepository(store);
    private final ProblemService problemService = new ProblemService(problemRepository);
    private final TopicService topicService = new TopicService(topicRepository, problemRepository);

    private final TableView<Problem> table = new TableView<>();
    private final ObservableList<Problem> tableData = FXCollections.observableArrayList();

    private final TextField searchField = new TextField();
    private final ComboBox<Difficulty> difficultyFilter = new ComboBox<>();
    private final ComboBox<Topic> topicFilter = new ComboBox<>();
    private final CheckBox pendingOnlyFilter = new CheckBox("Pending only");
    private final CheckBox reviewOnlyFilter = new CheckBox("Needs review only");

    private final Label statsLabel = new Label();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("LeetCode Tracker");

        BorderPane root = new BorderPane();
        root.setTop(buildToolbarAndFilters());
        root.setCenter(buildTable());
        root.setBottom(buildStatsBar());

        Scene scene = new Scene(root, 1000, 620);
        scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        stage.setScene(scene);
        stage.show();

        refreshTopicFilterItems();
        refreshTable();
    }

    private javafx.scene.layout.VBox buildToolbarAndFilters() {
        Button addButton = new Button("Add");
        addButton.setOnAction(e -> onAdd());

        Button editButton = new Button("Edit");
        editButton.setOnAction(e -> onEdit());

        Button deleteButton = new Button("Delete");
        deleteButton.setOnAction(e -> onDelete());

        Button markOptimalButton = new Button("Mark Optimal Done");
        markOptimalButton.setOnAction(e -> onMarkOptimalDone());

        Button manageTopicsButton = new Button("Manage Topics");
        manageTopicsButton.setOnAction(e -> onManageTopics());

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> refreshTable());

        HBox toolbar = new HBox(8, addButton, editButton, deleteButton, markOptimalButton, manageTopicsButton, refreshButton);
        toolbar.getStyleClass().add("toolbar-bar");

        searchField.setPromptText("Search title...");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        difficultyFilter.setPromptText("Any difficulty");
        difficultyFilter.getItems().setAll(Difficulty.values());
        difficultyFilter.setCellFactory(c -> displayNameCell());
        difficultyFilter.setButtonCell(displayNameCell());

        topicFilter.setPromptText("Any topic");
        topicFilter.setCellFactory(c -> topicNameCell());
        topicFilter.setButtonCell(topicNameCell());

        Button clearFiltersButton = new Button("Clear filters");
        clearFiltersButton.setOnAction(e -> {
            searchField.clear();
            difficultyFilter.setValue(null);
            topicFilter.setValue(null);
            pendingOnlyFilter.setSelected(false);
            reviewOnlyFilter.setSelected(false);
            refreshTable();
        });

        HBox filterBar = new HBox(10, new Label("Filters:"), searchField, difficultyFilter,
                topicFilter, pendingOnlyFilter, reviewOnlyFilter, clearFiltersButton);
        filterBar.getStyleClass().add("filter-bar");

        // Live filtering: re-apply on every change instead of needing an
        // "Apply" button. ChangeListener<Object> works for every control
        // type here (text, selection, boolean) without four different
        // listener signatures.
        ChangeListener<Object> reapply = (obs, oldV, newV) -> refreshTable();
        searchField.textProperty().addListener(reapply);
        difficultyFilter.valueProperty().addListener(reapply);
        topicFilter.valueProperty().addListener(reapply);
        pendingOnlyFilter.selectedProperty().addListener(reapply);
        reviewOnlyFilter.selectedProperty().addListener(reapply);

        javafx.scene.layout.VBox top = new javafx.scene.layout.VBox(toolbar, filterBar);
        return top;
    }

    private static ListCell<Difficulty> displayNameCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Difficulty item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getDisplayName());
            }
        };
    }

    private static ListCell<Topic> topicNameCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Topic item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        };
    }

    @SuppressWarnings("unchecked")
    private TableView<Problem> buildTable() {
        TableColumn<Problem, Number> numberCol = new TableColumn<>("#");
        numberCol.setCellValueFactory(data -> new javafx.beans.property.SimpleIntegerProperty(data.getValue().getNumber()));
        numberCol.setPrefWidth(50);

        TableColumn<Problem, String> titleCol = new TableColumn<>("Title");
        titleCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getTitle()));
        titleCol.setPrefWidth(200);

        TableColumn<Problem, String> difficultyCol = new TableColumn<>("Difficulty");
        difficultyCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getDifficulty().getDisplayName()));
        difficultyCol.setPrefWidth(90);

        TableColumn<Problem, String> topicsCol = new TableColumn<>("Topics");
        topicsCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(
                data.getValue().getTopics().stream().map(Topic::getName).sorted().collect(Collectors.joining(", "))));
        topicsCol.setPrefWidth(220);

        TableColumn<Problem, String> dateCol = new TableColumn<>("Date Solved");
        dateCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getDateSolved().toString()));
        dateCol.setPrefWidth(100);

        TableColumn<Problem, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getTimeComplexity()));
        timeCol.setPrefWidth(70);

        TableColumn<Problem, String> spaceCol = new TableColumn<>("Space");
        spaceCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getSpaceComplexity()));
        spaceCol.setPrefWidth(70);

        TableColumn<Problem, String> notesCol = new TableColumn<>("Notes");
        notesCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getNotes()));
        notesCol.setCellFactory(col -> notesCell());
        notesCol.setPrefWidth(160);

        TableColumn<Problem, Problem> pendingCol = new TableColumn<>("Optimal Pending");
        pendingCol.setCellValueFactory(data -> new javafx.beans.property.SimpleObjectProperty<>(data.getValue()));
        pendingCol.setCellFactory(col -> flagCell(Problem::isOptimalPending, "pending-flag"));
        pendingCol.setPrefWidth(110);

        TableColumn<Problem, Problem> reviewCol = new TableColumn<>("Needs Review");
        reviewCol.setCellValueFactory(data -> new javafx.beans.property.SimpleObjectProperty<>(data.getValue()));
        reviewCol.setCellFactory(col -> flagCell(Problem::isNeedsReview, "review-flag"));
        reviewCol.setPrefWidth(100);

        table.getColumns().setAll(List.of(numberCol, titleCol, difficultyCol, topicsCol,
                dateCol, timeCol, spaceCol, notesCol, pendingCol, reviewCol));
        table.setItems(tableData);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return table;
    }

    /**
     * One small helper shared by the two boolean-flag columns, instead of
     * writing the same "Yes in a colored, bold label, blank otherwise"
     * cell factory twice. {@code test} is which boolean to look at on a
     * given row; {@code styleClass} is which CSS class marks it.
     */
    private TableCell<Problem, Problem> flagCell(java.util.function.Predicate<Problem> test, String styleClass) {
        return new TableCell<>() {
            @Override
            protected void updateItem(Problem problem, boolean empty) {
                super.updateItem(problem, empty);
                getStyleClass().remove(styleClass);
                if (empty || problem == null) {
                    setText(null);
                } else if (test.test(problem)) {
                    setText("Yes");
                    getStyleClass().add(styleClass);
                } else {
                    setText("");
                }
            }
        };
    }

    /**
     * Notes can run long, so the table only ever shows a short preview.
     * Clicking a non-empty notes cell pops up a small read-only window
     * with the full text -- simpler than squeezing the whole note into
     * the row, and it keeps the Edit dialog as the only way to change it
     * from here.
     */
    private TableCell<Problem, String> notesCell() {
        TableCell<Problem, String> cell = new TableCell<>() {
            @Override
            protected void updateItem(String notes, boolean empty) {
                super.updateItem(notes, empty);
                if (empty || notes == null || notes.isBlank()) {
                    setText(null);
                } else {
                    setText(notes.length() > 40 ? notes.substring(0, 40) + "..." : notes);
                }
            }
        };
        cell.setOnMouseClicked(e -> {
            Problem problem = (Problem) cell.getTableRow().getItem();
            if (problem != null && problem.getNotes() != null && !problem.getNotes().isBlank()) {
                showNotesPopup(problem);
            }
        });
        return cell;
    }

    private void showNotesPopup(Problem problem) {
        TextArea area = new TextArea(problem.getNotes());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefSize(360, 220);

        Alert popup = new Alert(Alert.AlertType.INFORMATION);
        popup.setTitle("Notes");
        popup.setHeaderText("#" + problem.getNumber() + " " + problem.getTitle());
        popup.getDialogPane().setContent(area);
        popup.setResizable(true);
        popup.showAndWait();
    }

    private HBox buildStatsBar() {
        HBox bar = new HBox(statsLabel);
        bar.getStyleClass().add("stats-bar");
        bar.setPadding(new Insets(4));
        return bar;
    }

    private void refreshTopicFilterItems() {
        Topic current = topicFilter.getValue();
        List<Topic> topics = topicService.listTopics();
        topicFilter.getItems().setAll(topics);
        if (current != null && topics.contains(current)) {
            topicFilter.setValue(current);
        } else {
            topicFilter.setValue(null);
        }
    }

    /**
     * Pulls the full list from ProblemService and filters it HERE, by
     * combining every active filter control with simple stream
     * predicates, rather than adding a "filterByEverything(search,
     * difficulty, topic, pending, review)" method to ProblemService.
     * ProblemService already has filterByTitle/byDifficulty/byTopic/etc.
     * individually -- they just aren't meant to compose with each other,
     * and they don't need to be: combining simple pieces is the UI's job,
     * not the service layer's. Keeps ProblemService's surface small and
     * keeps this exact "search title AND difficulty AND topic AND..."
     * combination from leaking into a layer that has no business knowing
     * about checkboxes.
     */
    private void refreshTable() {
        String needle = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        Difficulty difficulty = difficultyFilter.getValue();
        Topic topic = topicFilter.getValue();
        boolean onlyPending = pendingOnlyFilter.isSelected();
        boolean onlyReview = reviewOnlyFilter.isSelected();

        List<Problem> filtered = problemService.findAll().stream()
                .filter(p -> needle.isEmpty() || p.getTitle().toLowerCase().contains(needle))
                .filter(p -> difficulty == null || p.getDifficulty() == difficulty)
                .filter(p -> topic == null || p.getTopics().contains(topic))
                .filter(p -> !onlyPending || p.isOptimalPending())
                .filter(p -> !onlyReview || p.isNeedsReview())
                .collect(Collectors.toList());

        tableData.setAll(filtered);
        updateStatsLabel();
    }

    private void updateStatsLabel() {
        Statistics stats = problemService.getStatistics();
        statsLabel.setText(String.format(
                "Total: %d   Pending: %d   Needs review: %d   Streak: %d day(s) (best %d)",
                stats.totalSolved(), stats.optimalPendingCount(), stats.needsReviewCount(),
                stats.currentStreak(), stats.longestStreak()));
    }

    private void onAdd() {
        Optional<Problem> result = ProblemDialog.showAddDialog(topicService);
        result.ifPresent(problem -> {
            try {
                problemService.addProblem(problem);
                refreshTable();
            } catch (DuplicateProblemException e) {
                showError(e.getMessage());
            }
        });
    }

    private void onEdit() {
        Problem selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a problem to edit first.");
            return;
        }
        Optional<Problem> result = ProblemDialog.showEditDialog(topicService, selected);
        result.ifPresent(problem -> {
            problemService.updateProblem(problem);
            refreshTable();
        });
    }

    private void onDelete() {
        Problem selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a problem to delete first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete problem #" + selected.getNumber() + " (" + selected.getTitle() + ")?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            problemService.deleteProblem(selected.getNumber());
            refreshTable();
        }
    }

    private void onMarkOptimalDone() {
        Problem selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a problem first.");
            return;
        }
        problemService.markOptimalDone(selected.getNumber());
        refreshTable();
    }

    private void onManageTopics() {
        new TopicManagerDialog(topicService).showAndWait();
        // Topics may have been renamed/deleted/added -- the filter
        // dropdown's items and the Topics column text both need to catch
        // up, hence refreshing both rather than just re-pulling problems.
        refreshTopicFilterItems();
        refreshTable();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
