import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the soft constraints (preferences) for one candidate placement.
 * A soft violation never blocks an assignment; it only produces a warning.
 *   SC-01 Theory before laboratory
 *   SC-02 Instructor preferred teaching times
 *   SC-03 No new gaps in the year group's day
 *   PREF  Preferred time or room from constraints.txt
 * SC-04 (consecutive hours) always holds: every block is placed as one consecutive block.
 */
public class SoftConstraintChecker {

    /** Returns every soft constraint the candidate would violate (empty list = all preferences met). */
    public List<Violation> check(Session s, int day, int start, Room room, Timetable timetable) {
        List<Violation> result = new ArrayList<>();
        int hours = s.getHours();
        String block = TimeSlot.rangeText(day, start, hours);

        // SC-01 Theory before laboratory.
        Session partner = s.getPartner();
        if (partner != null && !s.getCourse().getSession(SessionType.LAB).isLabMayPrecedeTheory()) {
            Assignment other = timetable.find(partner);
            if (other != null) {
                boolean labFirst;
                if (s.isLab()) {
                    labFirst = startsBeforeEnd(day, start, other.getDay(), other.getEndHour());
                } else {
                    labFirst = startsBeforeEnd(other.getDay(), other.getStartHour(), day, start + hours);
                }
                if (labFirst) {
                    String lab = s.isLab() ? s.getId() + " (" + block + ")" : partner.getId() + " (" + other.rangeText() + ")";
                    String theory = s.isLab() ? partner.getId() + " (" + other.rangeText() + ")" : s.getId() + " (" + block + ")";
                    result.add(new Violation("SC-01", lab + " would be before " + theory));
                }
            }
        }

        // SC-02 Instructor preferences.
        Instructor ins = s.getInstructor();
        if (!ins.prefers(day, start, hours)) {
            result.add(new Violation("SC-02", s.getId() + " placed on " + block + "; " + ins.getName()
                    + " prefers " + ins.getPreferredTimes()));
        }

        // Preferred requests from constraints.txt.
        TimeSlot pt = s.getPreferredStart();
        if (pt != null && (pt.getDay() != day || pt.getStartHour() != start)) {
            result.add(new Violation("PREF", s.getId() + " preferred time " + pt + " not used; placed on " + block));
        }
        Room pr = s.getPreferredRoom();
        if (pr != null && pr != room) {
            result.add(new Violation("PREF", s.getId() + " preferred room " + pr.getId() + " not used; placed in " + room.getId()));
        }

        // SC-03 Avoid unnecessary gaps in the year group's day.
        boolean[] before = yearDay(timetable, s.getYear(), day);
        boolean[] after = before.clone();
        for (int h = start; h < start + hours; h++) after[TimeSlot.slotIndex(h)] = true;
        int gapBefore = gapHours(before);
        int gapAfter = gapHours(after);
        if (gapAfter > gapBefore) {
            result.add(new Violation("SC-03", "Year " + s.getYear() + " will have a " + (gapAfter - gapBefore)
                    + "-hour gap on " + TimeSlot.DAY_NAMES[day] + " (" + gapText(after) + ")"));
        }
        return result;
    }

    /** True when the lab block starting at (labDay, labStart) starts before the theory block ends. */
    private static boolean startsBeforeEnd(int labDay, int labStart, int theoryDay, int theoryEnd) {
        return labDay < theoryDay || (labDay == theoryDay && labStart < theoryEnd);
    }

    /** Hours of the day already used by the year group. */
    private static boolean[] yearDay(Timetable t, int year, int day) {
        boolean[] used = new boolean[TimeSlot.SLOTS_PER_DAY];
        for (Assignment a : t.forYear(year)) {
            if (a.getDay() != day) continue;
            for (int h = a.getStartHour(); h < a.getEndHour(); h++) used[TimeSlot.slotIndex(h)] = true;
        }
        return used;
    }

    /** Free hours between the first and the last used hour of the day. */
    static int gapHours(boolean[] used) {
        int first = -1;
        int last = -1;
        for (int i = 0; i < used.length; i++) {
            if (used[i]) {
                if (first < 0) first = i;
                last = i;
            }
        }
        int gaps = 0;
        for (int i = first + 1; i < last; i++) {
            if (!used[i]) gaps++;
        }
        return first < 0 ? 0 : gaps;
    }

    /** Text such as "12:00-15:00" for the free hours between the first and last used hour. */
    static String gapText(boolean[] used) {
        int first = -1;
        int last = -1;
        for (int i = 0; i < used.length; i++) {
            if (used[i]) {
                if (first < 0) first = i;
                last = i;
            }
        }
        StringBuilder sb = new StringBuilder();
        int i = first + 1;
        while (i < last) {
            if (!used[i]) {
                int from = i;
                while (i < last && !used[i]) i++;
                if (sb.length() > 0) sb.append(", ");
                sb.append(TimeSlot.hourText(from + TimeSlot.FIRST_HOUR)).append('-')
                  .append(TimeSlot.hourText(i + TimeSlot.FIRST_HOUR));
            } else {
                i++;
            }
        }
        return sb.toString();
    }

    /**
     * Soft-constraint warnings of a whole timetable, e.g. after generation or a manual change.
     * Each assignment is checked against the rest of the timetable; gaps are reported per year and day.
     */
    public List<String> review(Timetable timetable) {
        Set<String> warnings = new LinkedHashSet<>();
        for (Assignment a : timetable.getAssignments()) {
            Timetable rest = timetable.without(a.getSession());
            for (Violation v : check(a.getSession(), a.getDay(), a.getStartHour(), a.getRoom(), rest)) {
                if (!v.getRule().equals("SC-03")) warnings.add(v.toString());
            }
        }
        for (int year = 1; year <= 4; year++) {
            for (int day = 0; day < TimeSlot.DAYS.length; day++) {
                boolean[] used = yearDay(timetable, year, day);
                int gaps = gapHours(used);
                if (gaps > 0) {
                    warnings.add("SC-03 Year " + year + " has a " + gaps + "-hour gap on "
                            + TimeSlot.DAY_NAMES[day] + " (" + gapText(used) + ")");
                }
            }
        }
        return new ArrayList<>(warnings);
    }
}
