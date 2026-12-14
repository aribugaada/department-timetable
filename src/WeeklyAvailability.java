/**
 * Marks one-hour slots of the week.
 * As unavailable periods it is used by Instructor (HC-07) and Room (HC-09);
 * as preferred periods it is used by Instructor (SC-02).
 */
public class WeeklyAvailability {
    private final boolean[][] marked = new boolean[TimeSlot.DAYS.length][TimeSlot.SLOTS_PER_DAY];
    private final StringBuilder description = new StringBuilder();

    /**
     * Parses a list such as "Mon 09-12, Fri 09-17" (separators "," or "|").
     * A bare day name ("Fri") marks the whole day; a day range ("Mon-Fri 09-12") marks every day in it.
     */
    public void parse(String text) {
        if (text == null || text.isBlank()) return;
        for (String part : text.split("[,|]")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            String[] tokens = p.split("\\s+");
            int firstDay;
            int lastDay;
            String[] days = tokens[0].split("-");
            firstDay = TimeSlot.parseDay(days[0]);
            lastDay = days.length > 1 ? TimeSlot.parseDay(days[1]) : firstDay;
            if (firstDay < 0 || lastDay < 0 || days.length > 2) {
                throw new IllegalArgumentException("unknown day \"" + tokens[0] + "\"");
            }
            if (lastDay < firstDay) throw new IllegalArgumentException("day range is reversed in \"" + p + "\"");
            int from = TimeSlot.FIRST_HOUR;
            int to = TimeSlot.LAST_HOUR;
            if (tokens.length > 1) {
                String[] range = tokens[1].split("-");
                if (range.length != 2) throw new IllegalArgumentException("invalid period \"" + p + "\"");
                from = TimeSlot.parseHour(range[0]);
                to = TimeSlot.parseHour(range[1]);
                if (to <= from) throw new IllegalArgumentException("period end must be after start in \"" + p + "\"");
            }
            for (int d = firstDay; d <= lastDay; d++) block(d, from, to);
            if (description.length() > 0) description.append(", ");
            description.append(TimeSlot.DAYS[firstDay]);
            if (lastDay != firstDay) description.append('-').append(TimeSlot.DAYS[lastDay]);
            description.append(' ').append(TimeSlot.hourText(from)).append('-').append(TimeSlot.hourText(to));
        }
    }

    public void block(int day, int fromHour, int toHour) {
        for (int h = fromHour; h < toHour; h++) {
            marked[day][TimeSlot.slotIndex(h)] = true;
        }
    }

    /** For unavailable periods: the hour is free when it is not marked. */
    public boolean isAvailable(int day, int hour) {
        return !marked[day][TimeSlot.slotIndex(hour)];
    }

    /** True when no hour of the block [start, start + hours) is marked. */
    public boolean isAvailable(int day, int start, int hours) {
        for (int h = start; h < start + hours; h++) {
            if (!isAvailable(day, h)) return false;
        }
        return true;
    }

    /** For preferred periods: true when every hour of the block is marked. */
    public boolean covers(int day, int start, int hours) {
        for (int h = start; h < start + hours; h++) {
            if (isAvailable(day, h)) return false;
        }
        return true;
    }

    /** True when nothing was marked. */
    public boolean isEmpty() {
        return description.length() == 0;
    }

    @Override
    public String toString() {
        return description.length() == 0 ? "none" : description.toString();
    }
}
