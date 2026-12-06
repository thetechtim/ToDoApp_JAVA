package de.todoapp;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Small application layer that owns task state and persistence. */
public final class TodoService {
    private final TodoRepository repository = new TodoRepository();
    private final List<Todo> todos = new ArrayList<>();
    private Path file;

    public TodoService(Path file) throws IOException { this.file = file; todos.addAll(repository.load(file)); }
    public List<Todo> todos() { return Collections.unmodifiableList(new ArrayList<>(todos)); }
    public Path file() { return file; }
    public void add(String title, Priority priority) throws IOException { todos.add(new Todo(title, priority)); save(); }
    public void update(String id, String title, Priority priority) throws IOException {
        for (int i = 0; i < todos.size(); i++) if (todos.get(i).id().equals(id)) {
            todos.set(i, todos.get(i).withDetails(title, priority)); save(); return;
        }
    }
    public void changePriority(String id, Priority priority) throws IOException {
        for (int i = 0; i < todos.size(); i++) if (todos.get(i).id().equals(id)) {
            Todo todo = todos.get(i); todos.set(i, todo.withDetails(todo.title(), priority)); save(); return;
        }
    }
    public void setDone(String id, boolean done) throws IOException {
        replace(id, todo -> todo.withDone(done)); save();
    }
    public void remove(String id) throws IOException { todos.removeIf(todo -> todo.id().equals(id)); save(); }
    public void save() throws IOException { repository.save(file, todos); }
    public void saveAs(Path destination) throws IOException { repository.save(destination, todos); file = destination; }
    public void open(Path source) throws IOException {
        List<Todo> loaded = repository.load(source);
        todos.clear(); todos.addAll(loaded); file = source;
    }
    private void replace(String id, java.util.function.UnaryOperator<Todo> change) {
        for (int i = 0; i < todos.size(); i++) if (todos.get(i).id().equals(id)) {
            todos.set(i, change.apply(todos.get(i))); return;
        }
    }
}
