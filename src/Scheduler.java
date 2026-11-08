import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Automatic timetable generation (Section 3.8). A simple rule-based "first valid combination" search:
 *
 *  Step 1  Sessions with a fixed time are placed first, only at that time.
 *  Step 2  The other sessions are processed in order: year group, course code, theory before lab.
 *          For each session the days Mon..Fri and start hours 09:00.. are tried in order, and for each
 *          time the suitable rooms from the smallest to the largest. A combination is accepted only if
 *          ConstraintChecker.checkHard() returns no violation. The first combination that also has no
 *          soft-constraint warning is taken; if none exists, the first valid one is taken with warnings.
 *  If no valid combination exists the session stays unscheduled with the reason.
 *
 * Limitation: the search never moves an already placed session, so it can leave a session unscheduled
 * even when a valid timetable exists.
 */
public class Scheduler {
    private final DataStore store;
    private final Timetable timetable;
    private final ConstraintChecker checker;
    private final List<String> log = new ArrayList<>();

    public Scheduler(DataStore store, Timetable timetable) {
        this.store = store;
        this.timetable = timetable;
        this.checker = new ConstraintChecker(timetable);
    }

    public ConstraintChecker getChecker() {
        return checker;
    }

    public List<String> getLog() {
        return log;
    }

    /** Builds a new timetable from the loaded data. */
    public void generate() {
        timetable.clear();
        log.clear();

        List<Session> fixed = new ArrayList<>();
        List<Session> others = new ArrayList<>();
        for (Session s : store.getAllSessions()) {
            if (s.hasFixedTime()) {
                fixed.add(s);
            } else {
                others.add(s);
            }
        }

        log.add("Step 1/2: Processing fixed-time requests...");
        if (fixed.isEmpty()) {
            log.add("  (no fixed-time requests)");
        }
        for (Session s : fixed) {
            if (!placeFixed(s)) {
                others.add(s); // a preferred fixed time that failed goes to normal search
            }
        }

        others.sort((a, b) -> {
            if (a.getYearGroup() != b.getYearGroup()) {
                return Integer.compare(a.getYearGroup(), b.getYearGroup());
            }
            int c = a.getCourse().getCode().compareTo(b.getCourse().getCode());
            return c != 0 ? c : a.getType().compareTo(b.getType()); // THEORY before LAB
        });

        log.add("");
        log.add("Step 2/2: Scheduling remaining sessions...");
        for (Session s : others) {
            placeBySearch(s);
        }
    }

    // ---------------------------------------------------------------- step 1

    /** Returns true if the session is finished (placed, or left unscheduled because the time is mandatory). */
    private boolean placeFixed(Session s) {
        TimeSlot slot = s.getFixedSlot();
        List<Violation> timeProblems = checker.checkTime(s, slot);
        if (timeProblems.isEmpty()) {
            for (Room room : candidateRooms(s)) {
                if (checker.checkRoom(s, slot, room).isEmpty()) {
                    List<Violation> soft = checker.checkSoft(s, slot, room);
                    timetable.assign(s, slot, room, soft);
                    log.add(String.format("  [OK]   %-10s %s %-6s (fixed by request)", s.getId(), slot, room.getId()));
                    logWarnings(s, soft);
                    return true;
                }
            }
        }
        if (!s.isFixedMandatory()) {
            log.add(String.format("  [WARN] %-10s preferred time %s not possible -> normal search", s.getId(), slot));
            return false;
        }
        UnscheduledSession u;
        if (!timeProblems.isEmpty()) {
            Violation v = timeProblems.get(0);
            u = new UnscheduledSession(s, UnscheduledSession.ProblemType.CONSTRAINT,
                    "Fixed time " + slot + " violates " + v.getCode() + ": " + v.getMessage());
        } else {
            u = noRoomResult(s, "at the fixed time " + slot);
        }
        timetable.markUnscheduled(u);
        log.add(String.format("  [FAIL] %-10s %s", s.getId(), u.getReason()));
        return true;
    }

    // ---------------------------------------------------------------- step 2

    private void placeBySearch(Session s) {
        List<Room> rooms = candidateRooms(s);
        if (rooms.isEmpty()) {
            UnscheduledSession u = noSuitableRoom(s);
            timetable.markUnscheduled(u);
            log.add(String.format("  [FAIL] %-10s %s", s.getId(), u.getReason()));
            return;
        }

        TimeSlot bestSlot = null;       // first valid combination with no soft warnings
        Room bestRoom = null;
        TimeSlot fallbackSlot = null;   // first valid combination at all
        Room fallbackRoom = null;
        int rejected = 0;
        int rejectedBeforeChoice = 0;
        boolean timeWasFreeSomewhere = false;  // instructor and year group free, but all rooms busy
        Map<String, Integer> reasons = new LinkedHashMap<>();
        Map<String, String> examples = new LinkedHashMap<>();

        search:
        for (TimeSlot slot : allSlots(s.getHours())) {
            List<Violation> timeProblems = checker.checkTime(s, slot);
            if (!timeProblems.isEmpty()) {
                rejected++;
                count(reasons, examples, timeProblems.get(0));
                continue;
            }
            timeWasFreeSomewhere = true;
            for (Room room : rooms) {
                List<Violation> roomProblems = checker.checkRoom(s, slot, room);
                if (!roomProblems.isEmpty()) {
                    rejected++;
                    count(reasons, examples, roomProblems.get(0));
                    continue;
                }
                if (fallbackSlot == null) {
                    fallbackSlot = slot;
                    fallbackRoom = room;
                    rejectedBeforeChoice = rejected;
                }
                if (checker.checkSoft(s, slot, room).isEmpty()) {
                    bestSlot = slot;
                    bestRoom = room;
                    rejectedBeforeChoice = rejected;
                    break search;
                }
            }
        }

        TimeSlot slot = bestSlot != null ? bestSlot : fallbackSlot;
        Room room = bestSlot != null ? bestRoom : fallbackRoom;
        if (slot != null) {
            List<Violation> soft = checker.checkSoft(s, slot, room);
            timetable.assign(s, slot, room, soft);
            String note = "";
            if (s.getRequiredRoom() == room) {
                note = "(special request: " + (s.isRequiredRoomMandatory() ? "must" : "prefers to") + " use " + room.getId() + ")";
            } else if (rejectedBeforeChoice > 0) {
                note = "(after " + rejectedBeforeChoice + " rejected attempts)";
            }
            log.add(String.format("  [OK]   %-10s %s %-6s %s", s.getId(), slot, room.getId(), note).stripTrailing());
            logWarnings(s, soft);
            return;
        }

        UnscheduledSession u;
        if (timeWasFreeSomewhere) {
            u = noRoomResult(s, "whenever the instructor and year group are free");
        } else {
            String code = mostFrequent(reasons);
            u = new UnscheduledSession(s, UnscheduledSession.ProblemType.CONSTRAINT,
                    "No valid time; most common reason " + code + ": " + examples.get(code));
        }
        timetable.markUnscheduled(u);
        log.add(String.format("  [FAIL] %-10s %s", s.getId(), u.getReason()));
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Rooms that can host the session (right type, enough seats), smallest first so that big rooms stay
     * free for big courses. A required room is tried first; a mandatory required room is the only choice.
     */
    public List<Room> candidateRooms(Session s) {
        List<Room> list = new ArrayList<>();
        Room required = s.getRequiredRoom();
        if (required != null && s.isRequiredRoomMandatory()) {
            if (required.isSuitableFor(s)) {
                list.add(required);
            }
            return list;
        }
        for (Room r : store.getRooms().values()) {
            if (r.isSuitableFor(s)) {
                list.add(r);
            }
        }
        list.sort((a, b) -> Integer.compare(a.getCapacity(), b.getCapacity()));
        if (required != null && list.remove(required)) {
            list.add(0, required);
        }
        return list;
    }

    /** Every possible block of the given length: Mon 09:00, Mon 10:00, ... Fri (17-length):00. */
    public static List<TimeSlot> allSlots(int length) {
        List<TimeSlot> list = new ArrayList<>();
        for (Day d : Day.values()) {
            for (int h = TimeSlot.FIRST_HOUR; h + length <= TimeSlot.LAST_HOUR; h++) {
                list.add(new TimeSlot(d, h, length));
            }
        }
        return list;
    }

    /** Reason when no room of the right type and size exists at all. */
    private UnscheduledSession noSuitableRoom(Session s) {
        Room required = s.getRequiredRoom();
        if (required != null && s.isRequiredRoomMandatory()) {
            List<Violation> v = checker.checkRoom(s, new TimeSlot(Day.MON, 9, s.getHours()), required);
            String why = v.isEmpty() ? "" : " (" + v.get(0).getCode() + ": " + v.get(0).getMessage() + ")";
            return new UnscheduledSession(s, UnscheduledSession.ProblemType.CONSTRAINT,
                    "Mandatory room " + required.getId() + " cannot host this session" + why);
        }
        String type = s.getRequiredRoomType().getLabel().toLowerCase();
        return new UnscheduledSession(s, UnscheduledSession.ProblemType.NO_ROOM,
                "HC-05: no " + type + " with capacity >= " + s.getStudents());
    }

    private UnscheduledSession noRoomResult(Session s, String when) {
        String type = s.getRequiredRoomType().getLabel().toLowerCase();
        return new UnscheduledSession(s, UnscheduledSession.ProblemType.NO_ROOM,
                "HC-02: every suitable " + type + " is busy " + when);
    }

    private void count(Map<String, Integer> reasons, Map<String, String> examples, Violation v) {
        reasons.put(v.getCode(), reasons.getOrDefault(v.getCode(), 0) + 1);
        examples.putIfAbsent(v.getCode(), v.getMessage());
    }

    private String mostFrequent(Map<String, Integer> reasons) {
        String best = null;
        for (Map.Entry<String, Integer> e : reasons.entrySet()) {
            if (best == null || e.getValue() > reasons.get(best)) {
                best = e.getKey();
            }
        }
        return best;
    }

    private void logWarnings(Session s, List<Violation> soft) {
        for (Violation v : soft) {
            log.add(String.format("  [WARN] %-10s %s: %s", s.getId(), v.getCode(), v.getMessage()));
        }
    }
}
