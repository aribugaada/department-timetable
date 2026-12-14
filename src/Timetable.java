import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds the assignments of one generated timetable and answers "is this free?" questions.
 * Overlap checks scan the assignment list; the data set is small (tens of sessions).
 */
public class Timetable {
    private final List<Assignment> assignments = new ArrayList<>();

    public void assign(Assignment a) { assignments.add(a); }

    public boolean remove(Session session) {
        return assignments.removeIf(a -> a.getSession() == session);
    }

    /** A copy of this timetable without the given session (used to check a session against the others). */
    public Timetable without(Session session) {
        Timetable copy = new Timetable();
        for (Assignment a : assignments) {
            if (a.getSession() != session) copy.assign(a);
        }
        return copy;
    }

    public List<Assignment> getAssignments() { return Collections.unmodifiableList(assignments); }

    public Assignment find(Session session) {
        for (Assignment a : assignments) {
            if (a.getSession() == session) return a;
        }
        return null;
    }

    public List<Assignment> forYear(int year) {
        List<Assignment> result = new ArrayList<>();
        for (Assignment a : assignments) {
            if (a.getSession().getYear() == year) result.add(a);
        }
        return result;
    }

    /** Returns the assignment covering (day, hour) for the given year group, or null. */
    public Assignment atYearSlot(int year, int day, int hour) {
        for (Assignment a : assignments) {
            if (a.getSession().getYear() == year && a.covers(day, hour)) return a;
        }
        return null;
    }

    /** HC-02: first assignment that uses the room in any hour of the block, or null. */
    public Assignment findRoomClash(Room room, int day, int start, int hours) {
        for (Assignment a : assignments) {
            if (a.getRoom() == room && overlaps(a, day, start, hours)) return a;
        }
        return null;
    }

    /** HC-01: first assignment taught by the instructor in any hour of the block, or null. */
    public Assignment findInstructorClash(Instructor instructor, int day, int start, int hours) {
        for (Assignment a : assignments) {
            if (a.getSession().getInstructor() == instructor && overlaps(a, day, start, hours)) return a;
        }
        return null;
    }

    /** HC-03: first assignment of the same year group in any hour of the block, or null. */
    public Assignment findYearClash(int year, int day, int start, int hours) {
        for (Assignment a : assignments) {
            if (a.getSession().getYear() == year && overlaps(a, day, start, hours)) return a;
        }
        return null;
    }

    /** True when the block [start, start + hours) on the day shares at least one hour with a. */
    private static boolean overlaps(Assignment a, int day, int start, int hours) {
        return a.getDay() == day && start < a.getEndHour() && a.getStartHour() < start + hours;
    }
}
