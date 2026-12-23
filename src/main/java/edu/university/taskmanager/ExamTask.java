package edu.university.taskmanager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class ExamTask implements Task {
    private final String subject;
    private final LocalDate examDate;

    public ExamTask(String subject, LocalDate examDate) {
        this.subject = Objects.requireNonNull(subject, "subject");
        this.examDate = Objects.requireNonNull(examDate, "examDate");
    }

    @Override
    public void displayTaskDetails() {
        System.out.printf("[EXAM]       Subject: %s | Exam date: %s%n",
                subject, examDate.format(DateTimeFormatter.ofPattern("dd MMM uuuu")));
    }
}
