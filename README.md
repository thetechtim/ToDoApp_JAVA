# Klar — Aufgaben, auf einen Blick

Eine Desktop-ToDo-App mit einer Java-Oberfläche, die sich am Design der Web-Version orientiert. Aufgaben werden in **Jetzt wichtig**, **Als Nächstes** und **Irgendwann** sortiert. Erledigte Aufgaben bleiben abrufbar.

## Starten

Benötigt wird ein installiertes JDK (Java 17 oder neuer). Im Projektordner:

```powershell
javac -d out src/main/java/de/todoapp/*.java
java -cp out de.todoapp.TodoApp
```

Alternativ die Dateien in einer Java-IDE öffnen und `TodoApp` starten.

## Windows-Installer erstellen

Mit einem JDK 17 oder neuer und dem WiX Toolset 3 lässt sich ein Windows-Installer mit eigener Java-Laufzeit erstellen. Danach im Projektordner ausführen:

```powershell
.\build-installer.ps1
```

Der Installer wird unter `dist/Klar-1.0.0.exe` abgelegt. Das WiX Toolset kann mit `winget install -e --id WiXToolset.WiXToolset` installiert werden. Alternativ die portablen WiX-3.14.1-Binärdateien in `build/wix` entpacken; das Buildskript erkennt sie dort automatisch.

## Speichern

Änderungen werden automatisch in `~/.todoapp/todos.properties` gespeichert. Im Menü **Datei** kannst du eine andere ToDo-Datei öffnen oder die aktuelle Liste an einem gewählten Ort speichern. Die Datei enthält Titel, Wichtigkeitsgruppe und Erledigt-Status.

## Oberfläche

Der Burger-Schalter klappt die linke Navigation ein und aus. Sie bietet Ansichten für alle Aufgaben, erledigte Aufgaben und jede Wichtigkeitsgruppe. Aufgaben lassen sich bearbeiten, abhaken und einer anderen Gruppe zuordnen. Der Dark Mode bleibt für den nächsten Start gespeichert.

## Aufbau

`Todo` und `Priority` bilden das UI-unabhängige Datenmodell. `TodoRepository` kümmert sich um Dateizugriffe, `TodoService` um den Aufgabenbestand und `TodoApp` um die Swing-Oberfläche. Diese Trennung hält die Datenlogik für eine spätere alternative Oberfläche wiederverwendbar.
