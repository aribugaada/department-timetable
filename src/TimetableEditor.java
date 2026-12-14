import java.util.List;

/**
 * Manual changes to a generated timetable (Section 3.9).
 * Every change goes through the same ConstraintChecker as automatic scheduling:
 * a hard-constraint violation rejects the change, a soft-constraint violation only gives a warning.
 */
public class TimetableEditor {
    private final ConstraintChecker checker = new ConstraintChecker();
    private final SoftConstraintChecker softChecker = new SoftConstraintChecker();
    private final Timetable timetable;
    private final List<UnassignedSession> unassigned;

    /** Result of checking a proposed change: hard is null when the change is allowed. */
    public static class Check {
        private final Violation hard;
        private final List<Violation> soft;

        Check(Violation hard, List<Violation> soft) {
            this.hard = hard;
            this.soft = soft;
        }

        public boolean isAllowed() { return hard == null; }
        public Violation getHard() { return hard; }
        public List<Violation> getSoft() { return soft; }
    }

    public TimetableEditor(Timetable timetable, List<UnassignedSession> unassigned) {
        this.timetable = timetable;
        this.unassigned = unassigned;
    }

    /**
     * Checks placing the session at (day, start, room). The session's own current assignment is
     * left out of the check, so moving a block by one hour does not conflict with itself.
     * The timetable is not changed.
     */
    public Check check(Session s, int day, int start, Room room) {
        Timetable others = timetable.without(s);
        Violation hard = checker.check(s, day, start, room, others);
        List<Violation> soft = hard == null ? softChecker.check(s, day, start, room, others) : List.of();
        return new Check(hard, soft);
    }

    /** Moves (or places) the session; call only after check(...) allowed it. */
    public Assignment apply(Session s, int day, int start, Room room) {
        timetable.remove(s);
        unassigned.removeIf(u -> u.getSession() == s);
        Assignment a = new Assignment(s, day, start, room);
        timetable.assign(a);
        return a;
    }

    /** Removes the session from the timetable and lists it as unscheduled (REMOVED). */
    public boolean remove(Session s) {
        Assignment a = timetable.find(s);
        if (a == null) return false;
        timetable.remove(s);
        unassigned.add(new UnassignedSession(s, UnassignedSession.ProblemType.REMOVED,
                "Removed by the coordinator (was " + a + ")"));
        return true;
    }
}
