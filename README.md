# Liste — ToDos

Eine kleine Desktop-ToDo-App auf Java-Basis. Sie ordnet offene Aufgaben in die Gruppen **Hoch**, **Mittel** und **Später** ein. Erledigte Aufgaben bleiben gesammelt sichtbar.

## Starten

Benötigt wird ein installiertes JDK (Java 17 oder neuer). Im Projektordner:

```powershell
javac -d out src/main/java/de/todoapp/*.java
java -cp out de.todoapp.TodoApp
```

Alternativ die Dateien in einer Java-IDE öffnen und `TodoApp` starten.

## Speichern

Änderungen werden automatisch in `~/.todoapp/todos.properties` gespeichert. Über **Öffnen** kann eine andere ToDo-Datei geladen werden; **Speichern unter…** legt eine Datei an einem gewählten Ort an. Die Datei enthält Titel, Wichtigkeitsgruppe und Erledigt-Status.

## Aufbau

`Todo` und `Priority` bilden das UI-unabhängige Datenmodell. `TodoRepository` kümmert sich um Dateizugriffe, `TodoService` um den Aufgabenbestand und `TodoApp` um die Swing-Oberfläche. Diese Trennung hält die Datenlogik für eine spätere alternative Oberfläche wiederverwendbar.
