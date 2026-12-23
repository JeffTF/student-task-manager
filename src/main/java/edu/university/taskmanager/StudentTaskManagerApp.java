package edu.university.taskmanager;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class StudentTaskManagerApp extends Application {
    private static final Path CSV_FILE = Path.of("tasks.csv");
    private static final String[] BACKGROUND_MESSAGES = {
            "Checking upcoming deadlines…",
            "Your task list is up to date.",
            "Tip: mark a task complete when you finish it."
    };

    private final ObservableList<TaskRecord> tasks = FXCollections.observableArrayList();
    private final ScheduledExecutorService background = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "task-manager-background-check");
        thread.setDaemon(true);
        return thread;
    });

    private Label feedbackLabel;
    private int messageIndex;

    @Override
    public void start(Stage stage) {
        loadTasks();

        Label heading = new Label("My coursework");
        heading.getStyleClass().add("page-title");
        Label subtitle = new Label("Keep assignments, exams, and milestones in one place.");
        subtitle.getStyleClass().add("subtitle");
        VBox intro = new VBox(5, heading, subtitle);

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Biology lab report");
        nameField.setAccessibleText("Task name");
        nameField.setTooltip(new Tooltip("Enter a short, clear task name."));
        nameField.setPrefColumnCount(22);

        DatePicker deadlinePicker = new DatePicker(LocalDate.now().plusDays(7));
        deadlinePicker.setAccessibleText("Task deadline");
        deadlinePicker.setTooltip(new Tooltip("Choose the task deadline."));

        Button addButton = new Button("＋  Add task");
        addButton.getStyleClass().add("primary-button");
        addButton.setTooltip(new Tooltip("Add this task to your list and save it to tasks.csv."));
        addButton.setOnAction(event -> addTask(nameField, deadlinePicker));
        nameField.setOnAction(event -> addButton.fire());

        HBox form = new HBox(10, nameField, deadlinePicker, addButton);
        form.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(nameField, Priority.ALWAYS);
        form.getStyleClass().add("form-card");

        Label listHeading = new Label("Tasks");
        listHeading.getStyleClass().add("section-title");
        ListView<TaskRecord> listView = new ListView<>(tasks);
        listView.setPlaceholder(new Label("No tasks yet. Add your first task above."));
        listView.setCellFactory(view -> new TaskCell());
        listView.setAccessibleText("Coursework task list. Use the checkboxes to mark tasks complete.");
        VBox.setVgrow(listView, Priority.ALWAYS);

        feedbackLabel = new Label("Saved to " + CSV_FILE.toAbsolutePath());
        feedbackLabel.getStyleClass().add("feedback");
        feedbackLabel.setWrapText(true);
        feedbackLabel.setTooltip(new Tooltip("Background checks run while this window is open."));

        VBox content = new VBox(16, intro, form, listHeading, listView, feedbackLabel);
        content.setPadding(new Insets(28, 34, 24, 34));
        content.getStyleClass().add("root-pane");
        BorderPane root = new BorderPane(content);

        Scene scene = new Scene(root, 900, 650);
        scene.getStylesheets().add(getClass().getResource("/task-manager.css").toExternalForm());
        stage.setTitle("Student Task Manager");
        stage.setMinWidth(760);
        stage.setMinHeight(540);
        stage.setScene(scene);
        stage.show();

        startBackgroundTicker();
    }

    private void addTask(TextField nameField, DatePicker deadlinePicker) {
        String name = nameField.getText().trim();
        LocalDate deadline = deadlinePicker.getValue();
        if (name.isEmpty()) {
            feedbackLabel.setText("Please enter a task name before adding it.");
            nameField.requestFocus();
            return;
        }
        if (deadline == null) {
            feedbackLabel.setText("Please choose a deadline.");
            return;
        }

        tasks.add(new TaskRecord(name, deadline, false));
        if (saveTasks()) {
            feedbackLabel.setText("Task added and saved to " + CSV_FILE.toAbsolutePath());
        }
        nameField.clear();
        nameField.requestFocus();
    }

    private void loadTasks() {
        if (!Files.exists(CSV_FILE))
            return;
        try (BufferedReader reader = Files.newBufferedReader(CSV_FILE, StandardCharsets.UTF_8)) {
            String row;
            boolean firstRow = true;
            while ((row = reader.readLine()) != null) {
                if (firstRow && row.equalsIgnoreCase("Task Name,Deadline,Status")) {
                    firstRow = false;
                    continue;
                }
                firstRow = false;
                String[] fields = parseCsvRow(row);
                if (fields.length < 3)
                    continue;
                try {
                    LocalDate date = LocalDate.parse(fields[1]);
                    boolean completed = fields[2].equalsIgnoreCase("Completed");
                    tasks.add(new TaskRecord(fields[0], date, completed));
                } catch (DateTimeParseException ignored) {
                    // Ignore malformed rows but continue loading the rest of the file.
                }
            }
        } catch (IOException exception) {
            System.err.println("Could not read " + CSV_FILE + ": " + exception.getMessage());
        }
    }


    private boolean saveTasks() {
        try (BufferedWriter writer = Files.newBufferedWriter(CSV_FILE, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            writer.write("Task Name,Deadline,Status");
            writer.newLine();
            for (TaskRecord task : tasks) {
                writer.write(csv(task.name) + "," + task.deadline + ","
                        + (task.completed ? "Completed" : "Pending"));
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            feedbackLabel.setText("Could not save tasks.csv: " + exception.getMessage());
            System.err.println("Could not save " + CSV_FILE + ": " + exception.getMessage());
            return false;
        }
    }

    private void startBackgroundTicker() {
        background.scheduleAtFixedRate(() -> {
            String message = BACKGROUND_MESSAGES[messageIndex++ % BACKGROUND_MESSAGES.length];
            System.out.println(message);
            Platform.runLater(() -> {
                if (feedbackLabel != null)
                    feedbackLabel.setText(message + "  •  Data file: " + CSV_FILE.toAbsolutePath());
            });
        }, 0, 5, TimeUnit.SECONDS);
    }

    private static String csv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Minimal quoted-field parser to support commas/quotes in task names. */
    private static String[] parseCsvRow(String row) {
        java.util.ArrayList<String> fields = new java.util.ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < row.length(); i++) {
            char c = row.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < row.length() && row.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString());
        return fields.toArray(String[]::new);
    }

    @Override
    public void stop() {
        background.shutdownNow();
    }

    private final class TaskCell extends ListCell<TaskRecord> {
        @Override
        protected void updateItem(TaskRecord task, boolean empty) {
            super.updateItem(task, empty);
            if (empty || task == null) {
                setGraphic(null);
                setText(null);
                return;
            }

            CheckBox done = new CheckBox();
            done.setSelected(task.completed);
            done.setAccessibleText("Mark " + task.name + " as completed");
            done.setTooltip(new Tooltip("Check to mark this task complete."));
            done.setOnAction(event -> {
                task.completed = done.isSelected();
                getListView().refresh();
                if (saveTasks()) {
                    feedbackLabel.setText(
                            task.completed
                                    ? "Task marked complete and saved."
                                    : "Task marked pending and saved.");

                }

            });

            Label title = new Label(task.name);
            title.getStyleClass().add("task-name");
            if (task.completed)
                title.getStyleClass().add("completed-task");
            Label metadata = new Label("Due " + task.deadline + "  •  "
                    + (task.completed ? "COMPLETED" : "PENDING"));
            metadata.getStyleClass().add("task-meta");

            VBox details = new VBox(4, title, metadata);
            HBox row = new HBox(14, done, details);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(10, 12, 10, 12));
            row.getStyleClass().add("task-row");
            setGraphic(row);
        }
    }

    private static final class TaskRecord {
        private final String name;
        private final LocalDate deadline;
        private boolean completed;

        private TaskRecord(String name, LocalDate deadline, boolean completed) {
            this.name = name;
            this.deadline = deadline;
            this.completed = completed;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
