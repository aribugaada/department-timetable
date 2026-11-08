/**
 * The two room types of the department (Section 3.4).
 */
public enum RoomType {
    CLASSROOM("Classroom"), LABORATORY("Laboratory");

    private final String label;

    RoomType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Parses "Classroom" / "Laboratory" / "Lab". Returns null if unknown. */
    public static RoomType parse(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim().toLowerCase();
        if (t.equals("classroom") || t.equals("class")) {
            return CLASSROOM;
        }
        if (t.equals("laboratory") || t.equals("lab")) {
            return LABORATORY;
        }
        return null;
    }
}
