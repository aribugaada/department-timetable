import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Formats timetables and reports as text, for the console or a file. */
public class TimetablePrinter {
    private static final int CELL = 16;

    /** Weekly grid of one year group, session details and that year's unscheduled sessions (Screen 4). */
    public String yearGrid(Timetable t, List<UnassignedSession> unassigned, int year) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== WEEKLY TIMETABLE - YEAR ").append(year).append(" ===\n");
        String line = "+" + "-".repeat(13) + ("+" + "-".repeat(CELL)).repeat(5) + "+\n";
        sb.append(line).append(String.format("| %-11s ", "Time"));
        for (String d : TimeSlot.DAY_NAMES) sb.append(String.format("| %-" + (CELL - 1) + "s", d));
        sb.append("|\n").append(line);
        for (int h = TimeSlot.FIRST_HOUR; h < TimeSlot.LAST_HOUR; h++) {
            sb.append(String.format("| %-11s ", TimeSlot.hourText(h) + "-" + TimeSlot.hourText(h + 1)));
            for (int d = 0; d < TimeSlot.DAYS.length; d++) {
                Assignment a = t.atYearSlot(year, d, h);
                String cell = a == null ? "" : a.getSession().getId() + " " + a.getRoom().getId();
                sb.append(String.format("| %-" + (CELL - 1) + "s", cell));
            }
            sb.append("|\n");
        }
        sb.append(line).append("T = Theory, L = Laboratory\n\nSession details:\n");
        List<Assignment> list = sorted(t.forYear(year));
        if (list.isEmpty()) sb.append("  (none)\n");
        for (Assignment a : list) sb.append("  ").append(detail(a)).append('\n');
        List<String> missing = new ArrayList<>();
        for (UnassignedSession u : unassigned) {
            if (u.getSession().getYear() == year) {
                missing.add(u.getSession().getId() + " (" + u.getSession().getHours() + " h)");
            }
        }
        if (!missing.isEmpty()) {
            sb.append("Not scheduled for Year ").append(year).append(": ")
              .append(String.join(", ", missing)).append(" -> see option 5\n");
        }
        return sb.toString();
    }

    /** Every scheduled session, ordered by day and hour. */
    public String allSessions(Timetable t) {
        StringBuilder sb = new StringBuilder("=== ALL SCHEDULED SESSIONS ===\n");
        sb.append(String.format("  %-10s %-36s %-4s %-12s %-15s %s%n", "Session", "Title", "Year", "Instructor", "Time", "Room"));
        for (Assignment a : sorted(t.getAssignments())) {
            Session s = a.getSession();
            sb.append(String.format("  %-10s %-36s %-4d %-12s %-15s %s%n", s.getId(), s.getCourse().getTitle(),
                    s.getYear(), s.getInstructor().getName(),
                    TimeSlot.rangeText(a.getDay(), a.getStartHour(), s.getHours()), a.getRoom().getId()));
        }
        sb.append("  Total: ").append(t.getAssignments().size()).append(" sessions\n");
        return sb.toString();
    }

    /** Unscheduled sessions, separating room shortages from other constraint problems (Screen 5). */
    public String unscheduled(List<UnassignedSession> unassigned) {
        StringBuilder sb = new StringBuilder("=== UNSCHEDULED SESSIONS ===\n");
        if (unassigned.isEmpty()) return sb.append("  All sessions were scheduled.\n").toString();
        sb.append(String.format("  %-2s %-10s %-4s %-5s %-8s %-10s %s%n", "#", "Session", "Year", "Hours", "Students", "Problem", "Reason"));
        int i = 1;
        int noRoom = 0;
        for (UnassignedSession u : unassigned) {
            Session s = u.getSession();
            sb.append(String.format("  %-2d %-10s %-4d %-5d %-8d %-10s %s%n", i++, s.getId(), s.getYear(),
                    s.getHours(), s.getStudents(), u.problemLabel(), u.getReason()));
            if (u.getProblemType() == UnassignedSession.ProblemType.NO_ROOM) noRoom++;
        }
        if (noRoom > 0) sb.append("  -> NO ROOM sessions can be solved with a classroom request (Code v6).\n");
        if (noRoom < unassigned.size()) sb.append("  -> CONSTRAINT sessions must be resolved by the coordinator.\n");
        return sb.toString();
    }

    public void save(Path file, Timetable t, List<UnassignedSession> unassigned, String summary) throws IOException {
        Files.createDirectories(file.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file))) {
            for (int y = 1; y <= 4; y++) out.println(yearGrid(t, unassigned, y));
            out.println(allSessions(t));
            out.println(unscheduled(unassigned));
            out.println(summary);
        }
    }

    private String detail(Assignment a) {
        Session s = a.getSession();
        return String.format("%-10s %-36s %-12s %-15s %s", s.getId(), s.getCourse().getTitle(),
                s.getInstructor().getName(), TimeSlot.rangeText(a.getDay(), a.getStartHour(), s.getHours()),
                a.getRoom().getId());
    }

    private static List<Assignment> sorted(List<Assignment> list) {
        List<Assignment> copy = new ArrayList<>(list);
        copy.sort(Comparator.comparingInt(Assignment::getDay).thenComparingInt(Assignment::getStartHour)
                .thenComparing(a -> a.getSession().getId()));
        return copy;
    }
}
