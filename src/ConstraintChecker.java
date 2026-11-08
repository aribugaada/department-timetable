import java.util.ArrayList;
import java.util.List;

/**
 * All scheduling rules in one place. The Scheduler and manual modification (Screen 6) both call
 * checkHard(), so a manual change is checked exactly like an automatic one.
 */
public class ConstraintChecker {
    private final Timetable timetable;

    public ConstraintChecker(Timetable timetable) {
        this.timetable = timetable;
    }

    // ------------------------------------------------------------ hard rules

    /** All hard-constraint violations for placing the session at slot in room. Empty list = valid. */
    public List<Violation> checkHard(Session session, TimeSlot slot, Room room) {
        List<Violation> list = checkTime(session, slot);
        list.addAll(checkRoom(session, slot, room));
        return list;
    }

    /** Rules that depend only on the time (HC-01, HC-03, HC-04, HC-07, HC-08). */
    public List<Violation> checkTime(Session session, TimeSlot slot) {
        List<Violation> list = new ArrayList<>();
        // HC-04 working hours
        if (!slot.isWithinWorkingHours()) {
            list.add(new Violation("HC-04", "Working hours: " + session.getId() + " must be between 09:00 and 17:00, Mon-Fri", true));
            return list; // other checks make no sense outside the week grid
        }
        // HC-08 fixed-time requirement
        if (session.hasFixedTime() && session.isFixedMandatory()
                && (session.getFixedSlot().getDay() != slot.getDay()
                || session.getFixedSlot().getStartHour() != slot.getStartHour())) {
            list.add(new Violation("HC-08", "Fixed time: " + session.getId() + " must be at " + session.getFixedSlot(), true));
        }
        // HC-07 instructor availability
        Instructor ins = session.getInstructor();
        TimeSlot off = ins.findUnavailableOverlap(slot);
        if (off != null) {
            list.add(new Violation("HC-07", "Instructor availability: " + ins.getName() + " is unavailable "
                    + describeOff(off), true));
        }
        for (Assignment a : timetable.getAssignments()) {
            Session other = a.getSession();
            if (other == session || !a.getSlot().overlaps(slot)) {
                continue;
            }
            // HC-01 instructor conflict
            if (other.getInstructor() == ins) {
                list.add(new Violation("HC-01", "Instructor conflict: " + ins.getName() + " teaches "
                        + other.getId() + " on " + a.getSlot(), true));
            }
            // HC-03 year-group conflict
            if (other.getYearGroup() == session.getYearGroup()) {
                list.add(new Violation("HC-03", "Year-group conflict: Year " + session.getYearGroup()
                        + " has " + other.getId() + " on " + a.getSlot(), true));
            }
        }
        return list;
    }

    /** Rules that depend on the room (HC-02, HC-05, HC-06, HC-09, mandatory room request). */
    public List<Violation> checkRoom(Session session, TimeSlot slot, Room room) {
        List<Violation> list = new ArrayList<>();
        if (room.getType() != session.getRequiredRoomType()) {
            list.add(new Violation("HC-06", "Room type: " + room.getId() + " is a " + room.getType().getLabel()
                    + ", " + session.getId() + " needs a " + session.getRequiredRoomType().getLabel(), true));
        }
        if (room.getCapacity() < session.getStudents()) {
            list.add(new Violation("HC-05", "Room capacity: " + room.getId() + " has " + room.getCapacity()
                    + " seats, " + session.getId() + " has " + session.getStudents() + " students", true));
        }
        if (session.getRequiredRoom() != null && session.isRequiredRoomMandatory() && session.getRequiredRoom() != room) {
            list.add(new Violation("SR", "Special request: " + session.getId() + " must use "
                    + session.getRequiredRoom().getId(), true));
        }
        if (!room.isAvailable(slot)) {
            list.add(new Violation("HC-09", "Room availability: " + room.getId() + " is closed during " + slot, true));
        }
        for (Assignment a : timetable.getAssignments()) {
            if (a.getSession() != session && a.getRoom() == room && a.getSlot().overlaps(slot)) {
                list.add(new Violation("HC-02", "Room conflict: " + room.getId() + " is used by "
                        + a.getSession().getId() + " on " + a.getSlot(), true));
            }
        }
        return list;
    }

    private String describeOff(TimeSlot off) {
        if (off.getLength() == TimeSlot.SLOTS_PER_DAY) {
            return "on " + off.getDay().getFullName();
        }
        return "on " + off;
    }

    // ------------------------------------------------------------ soft rules

    /** Soft-constraint warnings (SC-01 .. SC-03, preferred requests). They never block a placement. */
    public List<Violation> checkSoft(Session session, TimeSlot slot, Room room) {
        List<Violation> list = new ArrayList<>();
        Course course = session.getCourse();

        // SC-01 theory before laboratory
        if (!course.isLabMayPrecedeTheory()) {
            Session partner = course.getSession(session.getType() == SessionType.LAB ? SessionType.THEORY : SessionType.LAB);
            Assignment pa = partner == null ? null : timetable.getAssignment(partner);
            if (pa != null) {
                boolean labFirst = session.getType() == SessionType.LAB
                        ? slot.weekStart() < pa.getSlot().weekEnd()
                        : pa.getSlot().weekStart() < slot.weekEnd();
                if (labFirst) {
                    list.add(new Violation("SC-01", "Theory before lab: " + course.getCode()
                            + " laboratory is not after its theory session", false));
                }
            }
        }
        // SC-02 instructor preferences
        Instructor ins = session.getInstructor();
        if (!ins.prefers(slot)) {
            list.add(new Violation("SC-02", "Instructor preference: " + ins.getName() + " prefers "
                    + ins.preferenceText() + "; " + session.getId() + " placed on " + slot, false));
        }
        // SC-03 avoiding unnecessary gaps (a gap of 2 or more hours in a year group's day)
        String gap = newGap(session, slot);
        if (gap != null) {
            list.add(new Violation("SC-03", gap, false));
        }
        // Preferred special requests
        if (session.hasFixedTime() && !session.isFixedMandatory()
                && !(session.getFixedSlot().getDay() == slot.getDay() && session.getFixedSlot().getStartHour() == slot.getStartHour())) {
            list.add(new Violation("SR", "Preferred time " + session.getFixedSlot() + " for " + session.getId() + " not used", false));
        }
        if (session.getRequiredRoom() != null && !session.isRequiredRoomMandatory() && session.getRequiredRoom() != room) {
            list.add(new Violation("SR", "Preferred room " + session.getRequiredRoom().getId() + " for "
                    + session.getId() + " not used", false));
        }
        // SC-04: every block is placed in consecutive slots by design, so it is always satisfied.
        return list;
    }

    /**
     * Returns a warning text if placing the session creates a gap of 2+ hours in the year group's day
     * that did not exist before; otherwise null.
     */
    private String newGap(Session session, TimeSlot slot) {
        boolean[] before = new boolean[TimeSlot.SLOTS_PER_DAY];
        for (Assignment a : timetable.getAssignments()) {
            if (a.getSession() != session && a.getSession().getYearGroup() == session.getYearGroup()
                    && a.getSlot().getDay() == slot.getDay()) {
                for (int h = a.getSlot().getStartHour(); h < a.getSlot().getEndHour(); h++) {
                    before[h - TimeSlot.FIRST_HOUR] = true;
                }
            }
        }
        boolean[] after = before.clone();
        for (int h = slot.getStartHour(); h < slot.getEndHour(); h++) {
            after[h - TimeSlot.FIRST_HOUR] = true;
        }
        int[] gapBefore = longestGap(before);
        int[] gapAfter = longestGap(after);
        if (gapAfter[1] >= 2 && gapAfter[1] > gapBefore[1]) {
            int start = gapAfter[0] + TimeSlot.FIRST_HOUR;
            return "Gap: Year " + session.getYearGroup() + " will have a " + gapAfter[1] + "-hour gap on "
                    + slot.getDay().getFullName() + " (" + TimeSlot.hourText(start) + "-"
                    + TimeSlot.hourText(start + gapAfter[1]) + ")";
        }
        return null;
    }

    /** {start index, length} of the longest run of free hours between two busy hours. */
    private int[] longestGap(boolean[] busy) {
        int first = -1;
        int last = -1;
        for (int i = 0; i < busy.length; i++) {
            if (busy[i]) {
                if (first < 0) {
                    first = i;
                }
                last = i;
            }
        }
        int bestStart = 0;
        int bestLen = 0;
        int runStart = -1;
        for (int i = first + 1; first >= 0 && i < last; i++) {
            if (!busy[i]) {
                if (runStart < 0) {
                    runStart = i;
                }
                int len = i - runStart + 1;
                if (len > bestLen) {
                    bestLen = len;
                    bestStart = runStart;
                }
            } else {
                runStart = -1;
            }
        }
        return new int[] {bestStart, bestLen};
    }
}
