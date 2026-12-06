package de.todoapp;

/** The three simple priority groups shown by the app. */
public enum Priority {
    HIGH("Hoch", 0),
    MEDIUM("Mittel", 1),
    LOW("Später", 2);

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
