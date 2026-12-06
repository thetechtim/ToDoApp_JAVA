package de.todoapp;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.prefs.Preferences;

/** Desktop entry point and Swing view. */
public final class TodoApp extends JFrame {
    private static final Color ACCENT = new Color(90, 101, 240);
    private static final Color HIGH = new Color(238, 111, 92);
    private static final Color MEDIUM = new Color(226, 168, 65);
    private static final Color LOW = new Color(77, 172, 137);
    private static final Preferences PREFS = Preferences.userNodeForPackage(TodoApp.class);

    private final TodoService service;
    private final JPanel content = new JPanel();
    private final JTextField titleField = new JTextField();
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JLabel countLabel = new JLabel();
    private final JLabel fileLabel = new JLabel();
    private boolean dark;

    private TodoApp(TodoService service) {
        super("Lista — ToDos");
        this.service = service;
        dark = PREFS.getBoolean("darkMode", false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(620, 560));
        setSize(760, 760);
        setLocationRelativeTo(null);
        setContentPane(build());
        applyTheme();
        refresh();
    }

    private JPanel build() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBorder(new EmptyBorder(28, 36, 20, 36));

        JPanel header = new JPanel(new BorderLayout());
        JPanel heading = new JPanel(); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("DEIN KOPF, WIEDER FREI");
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 10)); eyebrow.setForeground(ACCENT);
        JLabel title = new JLabel("Meine ToDos"); title.setFont(new Font("SansSerif", Font.BOLD, 30));
        countLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        heading.add(eyebrow); heading.add(Box.createVerticalStrut(5)); heading.add(title); heading.add(Box.createVerticalStrut(3)); heading.add(countLabel);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        JButton open = quietButton("Öffnen"); open.addActionListener(e -> openFile());
        JButton save = quietButton("Speichern unter…"); save.addActionListener(e -> saveAs());
        JButton theme = quietButton("◐  Ansicht"); theme.addActionListener(e -> toggleTheme());
        actions.add(open); actions.add(save); actions.add(theme);
        header.add(heading, BorderLayout.WEST); header.add(actions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 15));
        center.setBorder(new EmptyBorder(26, 0, 0, 0));
        JPanel composer = new JPanel(new BorderLayout(10, 0));
        composer.setBorder(new EmptyBorder(14, 14, 14, 14));
        titleField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        titleField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(210, 214, 224)), new EmptyBorder(10, 11, 10, 11)));
        titleField.setToolTipText("Was möchtest du erledigen?");
        titleField.addActionListener(e -> addTodo());
        priorityBox.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JButton add = new JButton("Hinzufügen"); add.setFont(new Font("SansSerif", Font.BOLD, 13)); add.setForeground(Color.WHITE); add.setBackground(ACCENT); add.setFocusPainted(false); add.setBorder(new EmptyBorder(11, 16, 11, 16));
        add.addActionListener(e -> addTodo());
        composer.add(titleField, BorderLayout.CENTER);
        JPanel formRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); formRight.add(priorityBox); formRight.add(add);
        composer.add(formRight, BorderLayout.EAST);
        center.add(composer, BorderLayout.NORTH);

        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(2, 0, 12, 0));
        JScrollPane scroll = new JScrollPane(content); scroll.setBorder(null); scroll.getVerticalScrollBar().setUnitIncrement(16);
        center.add(scroll, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        fileLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(fileLabel, BorderLayout.WEST);
        JLabel hint = new JLabel("Automatisch gespeichert", SwingConstants.RIGHT); hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(hint, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private void refresh() {
        content.removeAll();
        List<Todo> todos = new ArrayList<>(service.todos());
        todos.sort(Comparator.comparing(Todo::done).thenComparingInt(t -> t.priority().order()).thenComparing(Todo::title, String.CASE_INSENSITIVE_ORDER));
        long open = todos.stream().filter(t -> !t.done()).count();
        countLabel.setText(open + (open == 1 ? " Aufgabe offen" : " Aufgaben offen"));
        for (Priority priority : Priority.values()) {
            List<Todo> group = new ArrayList<>();
            for (Todo todo : todos) if (!todo.done() && todo.priority() == priority) group.add(todo);
            if (!group.isEmpty()) {
                content.add(section(priority.label(), group.size(), color(priority)));
                for (Todo todo : group) content.add(row(todo, color(priority)));
                content.add(Box.createVerticalStrut(13));
            }
        }
        List<Todo> done = new ArrayList<>(); for (Todo todo : todos) if (todo.done()) done.add(todo);
        if (!done.isEmpty()) {
            content.add(section("Erledigt", done.size(), new Color(130, 140, 155)));
            for (Todo todo : done) content.add(row(todo, new Color(130, 140, 155)));
        }
        if (todos.isEmpty()) {
            JPanel empty = new JPanel(); empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS)); empty.setBorder(new EmptyBorder(65, 16, 65, 16));
            JLabel symbol = new JLabel("✳"); symbol.setFont(new Font("SansSerif", Font.PLAIN, 32)); symbol.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel message = new JLabel("Alles beginnt mit einem kleinen Schritt."); message.setFont(new Font("SansSerif", Font.PLAIN, 14)); message.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.add(symbol); empty.add(Box.createVerticalStrut(10)); empty.add(message); content.add(empty);
        }
        fileLabel.setText("Datei: " + service.file().toAbsolutePath());
        content.revalidate(); content.repaint();
    }

    private JPanel section(String name, int size, Color accent) {
        JPanel panel = new JPanel(new BorderLayout()); panel.setBorder(new EmptyBorder(6, 3, 7, 3));
        JLabel label = new JLabel(name.toUpperCase()); label.setFont(new Font("SansSerif", Font.BOLD, 11)); label.setForeground(accent);
        JLabel number = new JLabel(Integer.toString(size)); number.setFont(new Font("SansSerif", Font.PLAIN, 11));
        panel.add(label, BorderLayout.WEST); panel.add(number, BorderLayout.EAST); panel.setAlignmentX(Component.LEFT_ALIGNMENT); panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32)); return panel;
    }

    private JPanel row(Todo todo, Color accent) {
        JPanel panel = new JPanel(new BorderLayout(10, 0)); panel.setBorder(new EmptyBorder(9, 12, 9, 9));
        JPanel marker = new JPanel(); marker.setBackground(accent); marker.setPreferredSize(new Dimension(3, 26));
        JCheckBox check = new JCheckBox(todo.title(), todo.done()); check.setFont(new Font("SansSerif", Font.PLAIN, 14)); check.setOpaque(false); check.setFocusPainted(false);
        if (todo.done()) check.setForeground(new Color(135, 142, 153));
        check.addActionListener(e -> mutate(() -> service.setDone(todo.id(), check.isSelected())));
        JButton delete = new JButton("×"); delete.setFont(new Font("SansSerif", Font.PLAIN, 20)); delete.setToolTipText("Aufgabe löschen"); delete.setBorder(new EmptyBorder(0, 8, 0, 8)); delete.setContentAreaFilled(false); delete.setFocusPainted(false);
        delete.addActionListener(e -> mutate(() -> service.remove(todo.id())));
        panel.add(marker, BorderLayout.WEST); panel.add(check, BorderLayout.CENTER); panel.add(delete, BorderLayout.EAST);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT); panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48)); return panel;
    }

    private JButton quietButton(String text) {
        JButton button = new JButton(text); button.setFont(new Font("SansSerif", Font.PLAIN, 12)); button.setFocusPainted(false); button.setBorder(new EmptyBorder(8, 10, 8, 10)); return button;
    }
    private Color color(Priority priority) { return switch (priority) { case HIGH -> HIGH; case MEDIUM -> MEDIUM; case LOW -> LOW; }; }

    private void addTodo() {
        String title = titleField.getText().trim(); if (title.isEmpty()) { titleField.requestFocusInWindow(); return; }
        mutate(() -> service.add(title, (Priority) priorityBox.getSelectedItem())); titleField.setText(""); titleField.requestFocusInWindow();
    }
    private void mutate(IoAction action) { try { action.run(); refresh(); } catch (IOException ex) { showError(ex); } }
    private void openFile() {
        JFileChooser chooser = chooser(); if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { service.open(chooser.getSelectedFile().toPath()); refresh(); }
        catch (IOException ex) { showError(ex); }
    }
    private void saveAs() {
        JFileChooser chooser = chooser(); chooser.setSelectedFile(service.file().getFileName().toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destination = chooser.getSelectedFile().toPath();
        if (java.nio.file.Files.exists(destination) && JOptionPane.showConfirmDialog(this, "Die Datei ist bereits vorhanden. Überschreiben?", "Speichern", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { service.saveAs(destination); refresh(); }
        catch (IOException ex) { showError(ex); }
    }
    private JFileChooser chooser() { JFileChooser chooser = new JFileChooser(service.file().toAbsolutePath().getParent().toFile()); chooser.setDialogTitle("ToDo-Datei auswählen"); return chooser; }
    private void toggleTheme() { dark = !dark; PREFS.putBoolean("darkMode", dark); applyTheme(); }
    private void applyTheme() {
        Color bg = dark ? new Color(29, 32, 40) : new Color(247, 248, 251);
        Color surface = dark ? new Color(39, 43, 53) : Color.WHITE;
        Color fg = dark ? new Color(235, 237, 243) : new Color(38, 42, 52);
        Color muted = dark ? new Color(157, 164, 178) : new Color(112, 119, 132);
        getContentPane().setBackground(bg);
        recolor(getContentPane(), bg, surface, fg, muted);
        content.setBackground(bg);
        repaint();
    }
    private void recolor(Component component, Color bg, Color surface, Color fg, Color muted) {
        if (component instanceof JPanel panel) {
            boolean card = panel == content || panel.getBorder() != null && panel.getBorder().getClass().getName().contains("EmptyBorder") && panel.getComponentCount() >= 2;
            panel.setBackground(card ? surface : bg);
        } else if (component instanceof JLabel label) {
            if (label.getForeground() == Color.BLACK || label.getForeground().equals(UIManager.getColor("Label.foreground"))) label.setForeground(fg);
            else if (label == fileLabel || label == countLabel) label.setForeground(muted);
        } else if (component instanceof JTextField field) {
            field.setBackground(surface); field.setForeground(fg); field.setCaretColor(fg);
        } else if (component instanceof JComboBox<?>) { component.setBackground(surface); component.setForeground(fg); }
        else if (component instanceof JButton button && !(button.getBackground().equals(ACCENT))) { button.setBackground(surface); button.setForeground(fg); }
        if (component instanceof java.awt.Container container) for (Component child : container.getComponents()) recolor(child, bg, surface, fg, muted);
    }
    private void showError(IOException ex) { JOptionPane.showMessageDialog(this, "Die Datei konnte nicht gespeichert oder gelesen werden.\n\n" + ex.getMessage(), "Dateifehler", JOptionPane.ERROR_MESSAGE); }
    @FunctionalInterface private interface IoAction { void run() throws IOException; }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Path defaultFile = Paths.get(System.getProperty("user.home"), ".todoapp", "todos.properties");
                new TodoApp(new TodoService(defaultFile)).setVisible(true);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null, "Die ToDo-Datei konnte nicht geöffnet werden.\n" + ex.getMessage(), "Startfehler", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
