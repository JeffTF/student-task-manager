package edu.university.taskmanager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class AssignmentTask implements Task {
    private final String title;
    private final LocalDate dueDate;

    public AssignmentTask(String title, LocalDate dueDate) {
        this.title = Objects.requireNonNull(title, "title");
        this.dueDate = Objects.requireNonNull(dueDate, "dueDate");
    }

    @Override
    public void displayTaskDetails() {
        System.out.printf("[ASSIGNMENT] %s | Due date: %s%n",
                title, dueDate.format(DateTimeFormatter.ofPattern("dd MMM uuuu")));
    }
}
