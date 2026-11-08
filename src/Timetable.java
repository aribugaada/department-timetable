import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The weekly timetable: all assignments, the unscheduled sessions with their reasons,
 * and the soft-constraint warnings of each placed session.
 */
public class Timetable {
    private final List<Assignment> assignments = new ArrayList<>();
    private final Map<Session, UnscheduledSession> unscheduled = new LinkedHashMap<>();
    private final Map<Session, List<Violation>> warnings = new LinkedHashMap<>();

    public void clear() {
        assignments.clear();
        unscheduled.clear();
        warnings.clear();
    }

    /** Places a session. Any old assignment of the same session is replaced. */
    public void assign(Session session, TimeSlot slot, Room room, List<Violation> softWarnings) {
        remove(session);
        unscheduled.remove(session);
        assignments.add(new Assignment(session, slot, room));
        if (softWarnings != null && !softWarnings.isEmpty()) {
            warnings.put(session, new ArrayList<>(softWarnings));
        }
    }

    /** Removes the assignment of a session (if any). Returns the removed assignment or null. */
    public Assignment remove(Session session) {
        for (int i = 0; i < assignments.size(); i++) {
            if (assignments.get(i).getSession() == session) {
                warnings.remove(session);
                return assignments.remove(i);
            }
        }
        return null;
    }

    public void markUnscheduled(UnscheduledSession u) {
        remove(u.getSession());
        unscheduled.put(u.getSession(), u);
    }

    public Assignment getAssignment(Session session) {
        for (Assignment a : assignments) {
            if (a.getSession() == session) {
                return a;
            }
        }
        return null;
    }

    public boolean isScheduled(Session session) {
        return getAssignment(session) != null;
    }

    public List<Assignment> getAssignments() {
        return assignments;
    }

    /** Assignments sorted by day and start time. */
    public List<Assignment> getSortedAssignments() {
        List<Assignment> list = new ArrayList<>(assignments);
        list.sort((a, b) -> {
            int c = Integer.compare(a.getSlot().weekStart(), b.getSlot().weekStart());
            return c != 0 ? c : a.getSession().getId().compareTo(b.getSession().getId());
        });
        return list;
    }

    public List<Assignment> getAssignmentsForYear(int year) {
        List<Assignment> list = new ArrayList<>();
        for (Assignment a : getSortedAssignments()) {
            if (a.getSession().getYearGroup() == year) {
                list.add(a);
            }
        }
        return list;
    }

    /** The assignment of the given year group that uses the given hour, or null. */
    public Assignment findAt(int year, Day day, int hour) {
        for (Assignment a : assignments) {
            if (a.getSession().getYearGroup() == year && a.getSlot().containsHour(day, hour)) {
                return a;
            }
        }
        return null;
    }

    public List<UnscheduledSession> getUnscheduled() {
        return new ArrayList<>(unscheduled.values());
    }

    public UnscheduledSession getUnscheduledInfo(Session session) {
        return unscheduled.get(session);
    }

    public Map<Session, List<Violation>> getWarnings() {
        return warnings;
    }

    public boolean isEmpty() {
        return assignments.isEmpty() && unscheduled.isEmpty();
    }
}
