package de.todoapp;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** File persistence, kept separate from Swing so another UI can reuse it later. */
public final class TodoRepository {
    public List<Todo> load(Path file) throws IOException {
        if (!Files.exists(file)) return new ArrayList<>();
        Properties data = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) { data.load(reader); }
        int count;
        try { count = Integer.parseInt(data.getProperty("count", "0")); }
        catch (NumberFormatException ex) { throw new IOException("Die ToDo-Datei hat ein ungültiges Format.", ex); }
        if (count < 0 || count > 100_000) throw new IOException("Die ToDo-Datei enthält eine ungültige Anzahl Einträge.");
        List<Todo> todos = new ArrayList<>();
        try {
            for (int i = 0; i < count; i++) {
                String prefix = "todo." + i + ".";
                todos.add(new Todo(data.getProperty(prefix + "id"), data.getProperty(prefix + "title"),
                        Priority.valueOf(data.getProperty(prefix + "priority")),
                        Boolean.parseBoolean(data.getProperty(prefix + "done", "false"))));
            }
        } catch (RuntimeException ex) {
            throw new IOException("Ein Eintrag in der ToDo-Datei ist beschädigt.", ex);
        }
        return todos;
    }

    public void save(Path file, List<Todo> todos) throws IOException {
        Path absolute = file.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) Files.createDirectories(parent);
        Properties data = new Properties();
        data.setProperty("format", "todoapp-1");
        data.setProperty("count", Integer.toString(todos.size()));
        for (int i = 0; i < todos.size(); i++) {
            Todo todo = todos.get(i);
            String prefix = "todo." + i + ".";
            data.setProperty(prefix + "id", todo.id());
            data.setProperty(prefix + "title", todo.title());
            data.setProperty(prefix + "priority", todo.priority().name());
            data.setProperty(prefix + "done", Boolean.toString(todo.done()));
        }
        Path temp = Files.createTempFile(parent, "todos-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp)) { data.store(writer, "Meine ToDos"); }
            try { Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
