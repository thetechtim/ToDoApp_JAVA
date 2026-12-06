package de.todoapp;

import java.util.Objects;
import java.util.UUID;

/** A UI-independent task record. */
public final class Todo {
    private final String id;
    private final String title;
    private final Priority priority;
    private final boolean done;

    public Todo(String title, Priority priority) {
        this(UUID.randomUUID().toString(), title, priority, false);
    }

    public Todo(String id, String title, Priority priority, boolean done) {
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title).trim();
        this.priority = Objects.requireNonNull(priority);
        this.done = done;
        if (this.title.isEmpty()) throw new IllegalArgumentException("Der Titel darf nicht leer sein.");
    }

    public String id() { return id; }
    public String title() { return title; }
    public Priority priority() { return priority; }
    public boolean done() { return done; }
    public Todo withDone(boolean value) { return new Todo(id, title, priority, value); }
    public Todo withDetails(String newTitle, Priority newPriority) { return new Todo(id, newTitle, newPriority, done); }
}
