/**
 * The five working days of the week (HC-04).
 */
public enum Day {
    MON("Monday"), TUE("Tuesday"), WED("Wednesday"), THU("Thursday"), FRI("Friday");

    private final String fullName;

    Day(String fullName) {
        this.fullName = fullName;
    }

    public String getFullName() {
        return fullName;
    }

    /** Short name used in tables, e.g. "Mon". */
    public String getShortName() {
        return fullName.substring(0, 3);
    }

    /**
     * Parses "Mon", "monday", "MON" ... Returns null if the text is not a working day.
     */
    public static Day parse(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim().toLowerCase();
        for (Day d : values()) {
            String full = d.fullName.toLowerCase();
            if (t.equals(full) || t.equals(full.substring(0, 3))) {
                return d;
            }
        }
        return null;
    }
}
