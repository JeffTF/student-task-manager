package edu.university.taskmanager;

import java.time.LocalDate;
import java.util.List;

/**console demo for Q4: */
public final class TaskDetailsDemo {
    private TaskDetailsDemo() { }

    public static void main(String[] args) {
        List<Task> examples = List.of(
                new AssignmentTask("Research essay", LocalDate.of(2026, 12, 28)),
                new ExamTask("Introduction to Biology", LocalDate.of(2027, 1, 12))
        );

        System.out.println("Task details demo");
        System.out.println("-----------------");
        examples.forEach(Task::displayTaskDetails);
    }
}
