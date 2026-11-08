/**
 * A block of consecutive one-hour slots on one day, e.g. Wed 13:00-16:00.
 * startHour is 9..16, length is the number of hours.
 */
public class TimeSlot {
    public static final int FIRST_HOUR = 9;   // 09:00
    public static final int LAST_HOUR = 17;   // all sessions end by 17:00
    public static final int SLOTS_PER_DAY = LAST_HOUR - FIRST_HOUR; // 8

    private final Day day;
    private final int startHour;
    private final int length;

    public TimeSlot(Day day, int startHour, int length) {
        this.day = day;
        this.startHour = startHour;
        this.length = length;
    }

    public Day getDay() {
        return day;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getLength() {
        return length;
    }

    public int getEndHour() {
        return startHour + length;
    }

    /** HC-04: the block lies completely inside 09:00-17:00. */
    public boolean isWithinWorkingHours() {
        return day != null && startHour >= FIRST_HOUR && getEndHour() <= LAST_HOUR && length > 0;
    }

    /** True if this block contains the one-hour slot that starts at the given hour. */
    public boolean containsHour(Day d, int hour) {
        return day == d && hour >= startHour && hour < getEndHour();
    }

    /** True if the two blocks share at least one hour on the same day. */
    public boolean overlaps(TimeSlot other) {
        return other != null && day == other.day
                && startHour < other.getEndHour() && other.startHour < getEndHour();
    }

    /** Position in the week, used to compare "before / after" (SC-01). */
    public int weekStart() {
        return day.ordinal() * 24 + startHour;
    }

    public int weekEnd() {
        return day.ordinal() * 24 + getEndHour();
    }

    public static String hourText(int hour) {
        return String.format("%02d:00", hour);
    }

    /** "Wed 13:00-16:00" */
    @Override
    public String toString() {
        return day.getShortName() + " " + hourText(startHour) + "-" + hourText(getEndHour());
    }

    /**
     * Parses "Wed 13-16", "Wed 13:00-16:00" or just "Fri" (whole day).
     * Returns null if the text is invalid.
     */
    public static TimeSlot parse(String text) {
        if (text == null) {
            return null;
        }
        String[] parts = text.trim().split("\\s+");
        Day d = Day.parse(parts[0]);
        if (d == null) {
            return null;
        }
        if (parts.length == 1) {
            return new TimeSlot(d, FIRST_HOUR, SLOTS_PER_DAY);
        }
        String[] hours = parts[1].split("-");
        if (hours.length != 2) {
            return null;
        }
        try {
            int start = parseHour(hours[0]);
            int end = parseHour(hours[1]);
            TimeSlot slot = new TimeSlot(d, start, end - start);
            return slot.isWithinWorkingHours() ? slot : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseHour(String text) {
        String t = text.trim();
        if (t.contains(":")) {
            t = t.substring(0, t.indexOf(':'));
        }
        return Integer.parseInt(t);
    }
}
