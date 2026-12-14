/**
 * Marks which one-hour slots of the week are unavailable.
 * Used by Instructor (HC-07) and Room (HC-09).
 */
public class WeeklyAvailability {
    private final boolean[][] unavailable = new boolean[TimeSlot.DAYS.length][TimeSlot.SLOTS_PER_DAY];
    private final StringBuilder description = new StringBuilder();

    /**
     * Parses a list such as "Mon 09-12, Fri 09-17" (separators "," or "|").
     * A bare day name ("Fri") blocks the whole day.
     */
    public void parse(String text) {
        if (text == null || text.isBlank()) return;
        for (String part : text.split("[,|]")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            String[] tokens = p.split("\\s+");
            int day = TimeSlot.parseDay(tokens[0]);
            if (day < 0) throw new IllegalArgumentException("unknown day \"" + tokens[0] + "\"");
            int from = TimeSlot.FIRST_HOUR;
            int to = TimeSlot.LAST_HOUR;
            if (tokens.length > 1) {
                String[] range = tokens[1].split("-");
                if (range.length != 2) throw new IllegalArgumentException("invalid period \"" + p + "\"");
                from = TimeSlot.parseHour(range[0]);
                to = TimeSlot.parseHour(range[1]);
                if (to <= from) throw new IllegalArgumentException("period end must be after start in \"" + p + "\"");
            }
            block(day, from, to);
            if (description.length() > 0) description.append(", ");
            description.append(TimeSlot.DAYS[day]).append(' ')
                    .append(TimeSlot.hourText(from)).append('-').append(TimeSlot.hourText(to));
        }
    }

    public void block(int day, int fromHour, int toHour) {
        for (int h = fromHour; h < toHour; h++) {
            unavailable[day][TimeSlot.slotIndex(h)] = true;
        }
    }

    public boolean isAvailable(int day, int hour) {
        return !unavailable[day][TimeSlot.slotIndex(hour)];
    }

    /** True when every hour of the block [start, start + hours) is available. */
    public boolean isAvailable(int day, int start, int hours) {
        for (int h = start; h < start + hours; h++) {
            if (!isAvailable(day, h)) return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return description.length() == 0 ? "none" : description.toString();
    }
}
