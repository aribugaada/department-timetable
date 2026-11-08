import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

/**
 * Builds the readable outputs (Section 3.11): year-group grids, session lists, unscheduled list,
 * and the files saved by menu option 8.
 */
public class TimetablePrinter {
    private static final int CELL = 16;
    private final Timetable timetable;

    public TimetablePrinter(Timetable timetable) {
        this.timetable = timetable;
    }

    /** Weekly grid of one year group (Screen 4). */
    public String yearGrid(int year) {
        StringBuilder sb = new StringBuilder();
        String line = "+-------------+" + ("-".repeat(CELL) + "+").repeat(Day.values().length) + "\n";
        sb.append("=== WEEKLY TIMETABLE - YEAR ").append(year).append(" ===\n");
        sb.append(line);
        sb.append("| Time        |");
        for (Day d : Day.values()) {
            sb.append(pad(" " + d.getFullName(), CELL)).append("|");
        }
        sb.append("\n").append(line);
        for (int h = TimeSlot.FIRST_HOUR; h < TimeSlot.LAST_HOUR; h++) {
            sb.append("| ").append(TimeSlot.hourText(h)).append("-").append(TimeSlot.hourText(h + 1)).append(" |");
            for (Day d : Day.values()) {
                Assignment a = timetable.findAt(year, d, h);
                String text = a == null ? "" : " " + a.getSession().getId() + " " + a.getRoom().getId();
                sb.append(pad(text, CELL)).append("|");
            }
            sb.append("\n");
        }
        sb.append(line);
        sb.append("T = Theory, L = Laboratory\n\n");

        List<Assignment> list = timetable.getAssignmentsForYear(year);
        if (list.isEmpty()) {
            sb.append("No sessions scheduled for Year ").append(year).append(".\n");
        } else {
            sb.append("Session details:\n");
            for (Assignment a : list) {
                sb.append(detailLine(a)).append("\n");
            }
        }
        StringBuilder missing = new StringBuilder();
        for (UnscheduledSession u : timetable.getUnscheduled()) {
            if (u.getSession().getYearGroup() == year) {
                if (missing.length() > 0) {
                    missing.append(", ");
                }
                missing.append(u.getSession().getId()).append(" (").append(u.getSession().getHours()).append(" h)");
            }
        }
        if (missing.length() > 0) {
            sb.append("\nNot scheduled for Year ").append(year).append(": ").append(missing).append(" -> see option 5\n");
        }
        return sb.toString();
    }

    /** "  SENG201-T Object-Oriented Programming   Dr. Demir   Tue 09:00-12:00   A101" */
    public String detailLine(Assignment a) {
        Session s = a.getSession();
        return String.format("  %-10s %-38s %-12s %-16s %s", s.getId(), cut(s.getCourse().getTitle(), 38),
                s.getInstructor().getName(), a.getSlot(), a.getRoom().getId());
    }

    /** All scheduled sessions sorted by time (menu option 4). */
    public String allSessions() {
        StringBuilder sb = new StringBuilder("=== ALL SCHEDULED SESSIONS ===\n");
        sb.append(String.format("  %-10s %-38s %-12s %-16s %s   %s%n", "Session", "Title", "Instructor", "Time", "Room", "Year"));
        for (Assignment a : timetable.getSortedAssignments()) {
            sb.append(detailLine(a)).append("     ").append(a.getSession().getYearGroup()).append("\n");
        }
        sb.append("Total: ").append(timetable.getAssignments().size()).append(" scheduled sessions\n");
        return sb.toString();
    }

    /** Unscheduled sessions and soft-constraint warnings (Screen 5). */
    public String unscheduledReport() {
        StringBuilder sb = new StringBuilder("=== UNSCHEDULED SESSIONS ===\n");
        List<UnscheduledSession> list = timetable.getUnscheduled();
        if (list.isEmpty()) {
            sb.append("All sessions are scheduled.\n");
        } else {
            sb.append(String.format("%-2s %-10s %-4s %-5s %-8s %-11s %s%n", "#", "Session", "Year", "Hours", "Students", "Problem", "Reason"));
            int i = 1;
            int noRoom = 0;
            for (UnscheduledSession u : list) {
                Session s = u.getSession();
                sb.append(String.format("%-2d %-10s %-4d %-5d %-8d %-11s %s%n", i++, s.getId(), s.getYearGroup(),
                        s.getHours(), s.getStudents(), u.problemLabel(), u.getReason()));
                if (u.getProblemType() == UnscheduledSession.ProblemType.NO_ROOM) {
                    noRoom++;
                }
            }
            sb.append("\n");
            if (noRoom > 0) {
                sb.append("-> ").append(noRoom).append(" NO ROOM session(s) can be solved with a classroom request (option 7).\n");
            }
            if (noRoom < list.size()) {
                sb.append("-> CONSTRAINT sessions must be resolved by the coordinator (change the request or contact the instructor).\n");
            }
        }
        sb.append("\n=== SOFT-CONSTRAINT WARNINGS ===\n");
        Map<Session, List<Violation>> warnings = timetable.getWarnings();
        if (warnings.isEmpty()) {
            sb.append("No warnings.\n");
        }
        for (Map.Entry<Session, List<Violation>> e : warnings.entrySet()) {
            for (Violation v : e.getValue()) {
                sb.append("- ").append(v.getCode()).append(" ").append(e.getKey().getId()).append(": ").append(v.getMessage()).append("\n");
            }
        }
        return sb.toString();
    }

    /** Saves the full timetable as text and as CSV (menu option 8). Returns the file names. */
    public String saveToFiles(String folder) throws IOException {
        File dir = new File(folder);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("cannot create folder " + folder);
        }
        File txt = new File(dir, "timetable.txt");
        try (PrintWriter out = new PrintWriter(txt)) {
            for (int y = 1; y <= 4; y++) {
                out.println(yearGrid(y));
            }
            out.println(unscheduledReport());
        }
        File csv = new File(dir, "timetable.csv");
        try (PrintWriter out = new PrintWriter(csv)) {
            out.println("session,course,title,year,type,instructor,day,start,end,room");
            for (Assignment a : timetable.getSortedAssignments()) {
                Session s = a.getSession();
                out.println(String.join(",", s.getId(), s.getCourse().getCode(), s.getCourse().getTitle(),
                        String.valueOf(s.getYearGroup()), s.getType().name(), s.getInstructor().getName(),
                        a.getSlot().getDay().getShortName(), TimeSlot.hourText(a.getSlot().getStartHour()),
                        TimeSlot.hourText(a.getSlot().getEndHour()), a.getRoom().getId()));
            }
        }
        return txt.getPath() + " and " + csv.getPath();
    }

    private static String pad(String text, int width) {
        String t = cut(text, width);
        return t + " ".repeat(width - t.length());
    }

    private static String cut(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width);
    }
}
