package de.todoapp;

/** The three simple priority groups shown by the app. */
public enum Priority {
    HIGH("Jetzt wichtig", 0),
    MEDIUM("Als Nächstes", 1),
    LOW("Irgendwann", 2);

    private final String label;
    private final int order;

    Priority(String label, int order) {
        this.label = label;
        this.order = order;
    }

    public String label() { return label; }
    public int order() { return order; }

    @Override public String toString() { return label; }
}
