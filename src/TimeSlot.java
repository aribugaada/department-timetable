/**
 * Weekly timetable structure: five working days, one-hour slots from 09:00 to 17:00.
 * A TimeSlot is a day index (0 = Monday) and a start hour (9..16).
 */
public class TimeSlot {
    public static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};
    public static final String[] DAY_NAMES = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
    public static final int FIRST_HOUR = 9;
    public static final int LAST_HOUR = 17;          // every session must end by 17:00
    public static final int SLOTS_PER_DAY = LAST_HOUR - FIRST_HOUR;

    private final int day;
    private final int startHour;

    public TimeSlot(int day, int startHour) {
        this.day = day;
        this.startHour = startHour;
    }

    public int getDay() { return day; }
    public int getStartHour() { return startHour; }

    /** Index of an hour inside a day's slot array (09:00 -> 0, 16:00 -> 7). */
    public static int slotIndex(int hour) { return hour - FIRST_HOUR; }

    /** Returns the day index for "Mon".."Fri" (case-insensitive), or -1. */
    public static int parseDay(String text) {
        String t = text.trim();
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(t) || DAY_NAMES[i].equalsIgnoreCase(t)) return i;
        }
        return -1;
    }

    /** Parses "Wed 13" or "Wed 13:00". Throws IllegalArgumentException on bad input. */
    public static TimeSlot parse(String text) {
        String[] parts = text.trim().split("\\s+");
        if (parts.length != 2) throw new IllegalArgumentException("expected \"Day HH\" but found \"" + text + "\"");
        int day = parseDay(parts[0]);
        if (day < 0) throw new IllegalArgumentException("unknown day \"" + parts[0] + "\"");
        int hour = parseHour(parts[1]);
        return new TimeSlot(day, hour);
    }

    public static int parseHour(String text) {
        String t = text.trim();
        if (t.contains(":")) t = t.substring(0, t.indexOf(':'));
        int hour;
        try {
            hour = Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid hour \"" + text + "\"");
        }
        if (hour < FIRST_HOUR || hour > LAST_HOUR) {
            throw new IllegalArgumentException("hour " + hour + " is outside 09-17");
        }
        return hour;
    }

    public static String hourText(int hour) {
        return String.format("%02d:00", hour);
    }

    public static String rangeText(int day, int start, int hours) {
        return DAYS[day] + " " + hourText(start) + "-" + hourText(start + hours);
    }

    @Override
    public String toString() {
        return DAYS[day] + " " + hourText(startHour);
    }
}
