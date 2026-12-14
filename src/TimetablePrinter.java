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
        int removed = 0;
        for (UnassignedSession u : unassigned) {
            Session s = u.getSession();
            sb.append(String.format("  %-2d %-10s %-4d %-5d %-8d %-10s %s%n", i++, s.getId(), s.getYear(),
                    s.getHours(), s.getStudents(), u.problemLabel(), u.getReason()));
            if (u.getProblemType() == UnassignedSession.ProblemType.NO_ROOM) noRoom++;
            if (u.getProblemType() == UnassignedSession.ProblemType.REMOVED) removed++;
        }
        if (noRoom > 0) sb.append("  -> NO ROOM sessions can be solved with a classroom request (option 7).\n");
        if (noRoom + removed < unassigned.size()) {
            sb.append("  -> CONSTRAINT sessions must be resolved by the coordinator (change the request or contact the instructor).\n");
        }
        if (removed > 0) sb.append("  -> REMOVED sessions can be placed again with option 6.\n");
        return sb.toString();
    }

    /** Soft-constraint warnings of the current timetable (Screen 5). */
    public String softWarnings(List<String> warnings) {
        StringBuilder sb = new StringBuilder("=== SOFT-CONSTRAINT WARNINGS ===\n");
        if (warnings.isEmpty()) return sb.append("  None: every preference is met.\n").toString();
        for (String w : warnings) sb.append("  - ").append(w).append('\n');
        return sb.toString();
    }

    public void save(Path file, Timetable t, List<UnassignedSession> unassigned, List<String> warnings,
                     String summary) throws IOException {
        Files.createDirectories(file.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file))) {
            for (int y = 1; y <= 4; y++) out.println(yearGrid(t, unassigned, y));
            out.println(allSessions(t));
            out.println(unscheduled(unassigned));
            out.println(softWarnings(warnings));
            out.println(summary);
        }
    }

    /** One row per scheduled session, for opening in Excel or another spreadsheet. */
    public void saveCsv(Path file, Timetable t) throws IOException {
        Files.createDirectories(file.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file))) {
            out.println("session,course,title,type,year,instructor,day,start,end,room,students");
            for (Assignment a : sorted(t.getAssignments())) {
                Session s = a.getSession();
                out.println(String.join(",", s.getId(), s.getCourse().getCode(), csv(s.getCourse().getTitle()),
                        s.getType() == SessionType.LAB ? "Laboratory" : "Theory", String.valueOf(s.getYear()),
                        csv(s.getInstructor().getName()), TimeSlot.DAY_NAMES[a.getDay()],
                        TimeSlot.hourText(a.getStartHour()), TimeSlot.hourText(a.getEndHour()),
                        a.getRoom().getId(), String.valueOf(s.getStudents())));
            }
        }
    }

    /** Quotes a CSV field when it contains a comma or a quote. */
    private static String csv(String value) {
        if (value.contains(",") || value.contains("\"")) return "\"" + value.replace("\"", "\"\"") + "\"";
        return value;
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
