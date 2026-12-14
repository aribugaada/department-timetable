/** The two room types of the department (HC-06). */
public enum RoomType {
    CLASSROOM("Classroom"),
    LABORATORY("Laboratory");

    private final String label;

    RoomType(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Parses "Classroom" / "Laboratory" (also "Lab"), case-insensitive; returns null if unknown. */
    public static RoomType parse(String text) {
        String t = text.trim().toLowerCase();
        if (t.equals("classroom")) return CLASSROOM;
        if (t.equals("laboratory") || t.equals("lab")) return LABORATORY;
        return null;
    }
}
