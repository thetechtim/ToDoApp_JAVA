# Klar — Aufgaben, auf einen Blick

Eine Desktop-ToDo-App mit einer Java-Oberfläche, die sich am Design der Web-Version orientiert. Aufgaben werden in **Jetzt wichtig**, **Als Nächstes** und **Irgendwann** sortiert. Erledigte Aufgaben bleiben abrufbar.

## Starten

Benötigt wird ein installiertes JDK (Java 17 oder neuer). Im Projektordner:

```powershell
javac -d out src/main/java/de/todoapp/*.java
java -cp out de.todoapp.TodoApp
```

Alternativ die Dateien in einer Java-IDE öffnen und `TodoApp` starten.

## Speichern

Änderungen werden automatisch in `~/.todoapp/todos.properties` gespeichert. Im Menü **Datei** kannst du eine andere ToDo-Datei öffnen oder die aktuelle Liste an einem gewählten Ort speichern. Die Datei enthält Titel, Wichtigkeitsgruppe und Erledigt-Status.

## Oberfläche

Der Burger-Schalter klappt die linke Navigation ein und aus. Sie bietet Ansichten für alle Aufgaben, erledigte Aufgaben und jede Wichtigkeitsgruppe. Aufgaben lassen sich suchen, bearbeiten, abhaken und einer anderen Gruppe zuordnen. Der Dark Mode bleibt für den nächsten Start gespeichert.

## Aufbau

`Todo` und `Priority` bilden das UI-unabhängige Datenmodell. `TodoRepository` kümmert sich um Dateizugriffe, `TodoService` um den Aufgabenbestand und `TodoApp` um die Swing-Oberfläche. Diese Trennung hält die Datenlogik für eine spätere alternative Oberfläche wiederverwendbar.
