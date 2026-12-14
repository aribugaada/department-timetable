import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rule-based first-fit scheduling algorithm.
 *
 * Step 1: sessions with a mandatory fixed time are placed first, only at that time.
 * Step 2: the remaining sessions, in course-file order (theory block before laboratory block):
 *   - if no room has the right type and enough seats, the session is NO ROOM at once;
 *   - otherwise days Mon..Fri, start hours 09:00..(17:00 - hours), rooms by ascending capacity
 *     are tried in that order; the first candidate with no hard-constraint violation is assigned;
 *   - if every candidate is rejected, the session is unassigned with the rules that blocked it.
 */
public class Scheduler {
    private final ConstraintChecker checker = new ConstraintChecker();
    private Timetable timetable = new Timetable();
    private final List<UnassignedSession> unassigned = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private final Map<Session, List<String>> trace = new LinkedHashMap<>();
    private int totalSessions;

    public Timetable getTimetable() { return timetable; }
    public List<UnassignedSession> getUnassigned() { return unassigned; }
    public List<String> getLog() { return log; }
    public int getTotalSessions() { return totalSessions; }

    /** Rejected candidates of one session, in the order they were tried. */
    public List<String> getTrace(Session s) { return trace.getOrDefault(s, new ArrayList<>()); }

    public Timetable generate(DataSet data) {
        timetable = new Timetable();
        unassigned.clear();
        log.clear();
        trace.clear();
        List<Session> sessions = data.getSessions();
        totalSessions = sessions.size();
        List<Room> rooms = sortedRooms(data);

        log.add("Step 1/2: Processing fixed-time requests...");
        for (Session s : sessions) {
            if (s.hasFixedTime()) scheduleFixed(s, rooms);
        }
        log.add("Step 2/2: Scheduling remaining sessions...");
        for (Session s : sessions) {
            if (!s.hasFixedTime()) scheduleSession(s, rooms);
        }
        return timetable;
    }

    /** Rooms ordered by capacity (smallest first), so a session takes the smallest room that fits. */
    private List<Room> sortedRooms(DataSet data) {
        List<Room> rooms = new ArrayList<>(data.getRooms().values());
        rooms.sort(Comparator.comparingInt(Room::getCapacity).thenComparing(Room::getId));
        return rooms;
    }

    /** Rooms this session may try: only the required room if there is one, otherwise all rooms. */
    private List<Room> candidateRooms(Session s, List<Room> rooms) {
        if (s.getRequiredRoom() != null) return List.of(s.getRequiredRoom());
        return rooms;
    }

    /** A mandatory fixed-time session is never moved: try each room at the fixed time only. */
    private void scheduleFixed(Session s, List<Room> rooms) {
        int day = s.getFixedStart().getDay();
        int start = s.getFixedStart().getStartHour();
        if (!hasSuitableRoom(s, rooms)) {
            recordNoRoom(s);
            return;
        }
        Violation decisive = null;
        for (Room room : candidateRooms(s, rooms)) {
            Violation v = checker.check(s, day, start, room, timetable);
            if (v == null) {
                place(s, day, start, room, "(fixed by request)");
                return;
            }
            reject(s, day, start, room, v);
            // Room-type and capacity failures only say "wrong room"; keep the more informative rule.
            if (decisive == null || isRoomOnly(decisive)) decisive = v;
        }
        String reason = "Fixed time " + TimeSlot.rangeText(day, start, s.getHours()) + " violates "
                + decisive.getRule() + ": " + decisive.getMessage();
        unassigned.add(new UnassignedSession(s, UnassignedSession.ProblemType.CONSTRAINT, reason));
        log.add(String.format("  [FAIL] %-10s %s", s.getId(), reason));
    }

    /** First-fit search over day -> start hour -> room. */
    private void scheduleSession(Session s, List<Room> rooms) {
        if (!hasSuitableRoom(s, rooms)) {
            recordNoRoom(s);
            return;
        }
        int rejected = 0;
        Map<String, Integer> ruleCounts = new LinkedHashMap<>();
        for (int day = 0; day < TimeSlot.DAYS.length; day++) {
            for (int start = TimeSlot.FIRST_HOUR; start + s.getHours() <= TimeSlot.LAST_HOUR; start++) {
                for (Room room : candidateRooms(s, rooms)) {
                    Violation v = checker.check(s, day, start, room, timetable);
                    if (v == null) {
                        String note = rejected == 0 ? "" : "(after " + rejected + " rejected candidates)";
                        if (s.getRequiredRoom() != null) note = (note + " (special request: must use "
                                + s.getRequiredRoom().getId() + ")").trim();
                        place(s, day, start, room, note);
                        return;
                    }
                    reject(s, day, start, room, v);
                    rejected++;
                    ruleCounts.merge(v.getRule(), 1, Integer::sum);
                }
            }
        }
        // Every day, start hour and room was rejected.
        StringBuilder reason = new StringBuilder("All " + rejected + " candidates rejected:");
        ruleCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .forEach(e -> reason.append(' ').append(e.getKey()).append(" x").append(e.getValue()).append(','));
        reason.setLength(reason.length() - 1);
        unassigned.add(new UnassignedSession(s, UnassignedSession.ProblemType.CONSTRAINT, reason.toString()));
        log.add(String.format("  [FAIL] %-10s %s", s.getId(), reason));
    }

    /** HC-05 and HC-06 do not depend on time, so they can be decided before the search starts. */
    private boolean hasSuitableRoom(Session s, List<Room> rooms) {
        for (Room room : candidateRooms(s, rooms)) {
            if (room.isSuitableFor(s)) return true;
        }
        return false;
    }

    private void recordNoRoom(Session s) {
        String type = s.getRequiredRoomType().getLabel().toLowerCase();
        String reason;
        if (s.getRequiredRoom() != null) {
            Room r = s.getRequiredRoom();
            reason = "HC-05/HC-06: required room " + r.getId() + " (" + r.getType().getLabel() + ", "
                    + r.getCapacity() + " seats) does not suit " + s.getStudents() + " students";
        } else {
            reason = "HC-05: no " + type + " with capacity >= " + s.getStudents();
        }
        unassigned.add(new UnassignedSession(s, UnassignedSession.ProblemType.NO_ROOM, reason));
        log.add(String.format("  [FAIL] %-10s %s", s.getId(), reason));
    }

    private static boolean isRoomOnly(Violation v) {
        return v.getRule().equals("HC-05") || v.getRule().equals("HC-06") || v.getRule().equals("REQ");
    }

    private void place(Session s, int day, int start, Room room, String note) {
        Assignment a = new Assignment(s, day, start, room);
        timetable.assign(a);
        log.add(String.format("  [OK]   %-10s %s %s %s", s.getId(),
                TimeSlot.rangeText(day, start, s.getHours()), room.getId(), note).stripTrailing());
    }

    private void reject(Session s, int day, int start, Room room, Violation v) {
        trace.computeIfAbsent(s, k -> new ArrayList<>()).add(
                TimeSlot.rangeText(day, start, s.getHours()) + " " + room.getId() + " -> " + v);
    }

    public String summaryLine() {
        return "SUMMARY  Total sessions: " + totalSessions
                + " | Scheduled: " + timetable.getAssignments().size()
                + " | Unscheduled: " + unassigned.size();
    }
}
