import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * Console menu of the Department Course Timetable Management System.
 * Usage: java -cp out Main [dataFolder] [--echo]   (default data folder: data)
 */
public class Main {
    private static final Scanner in = new Scanner(System.in);
    private static String dataFolder = "data";
    private static DataSet data;
    private static final Scheduler scheduler = new Scheduler();
    private static final TimetablePrinter printer = new TimetablePrinter();
    private static boolean generated = false;
    private static boolean echo = false;   // --echo repeats piped input so a saved transcript is readable

    /** Reads one line of user input; returns "" at end of input. */
    private static String readLine() {
        String line = in.hasNextLine() ? in.nextLine().trim() : "";
        if (echo) System.out.println(line);
        return line;
    }

    public static void main(String[] args) {
        for (String arg : args) {
            if (arg.equals("--echo")) echo = true;
            else dataFolder = arg;
        }
        int choice = -1;
        while (choice != 0) {
            printMenu();
            if (!in.hasNextLine()) break;
            String line = readLine();
            try {
                choice = Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number from the menu.");
                continue;
            }
            switch (choice) {
                case 1 -> loadData();
                case 2 -> generate();
                case 3 -> viewYear();
                case 4 -> { if (ready()) System.out.print(printer.allSessions(scheduler.getTimetable())); }
                case 5 -> viewUnscheduled();
                case 6 -> modify();
                case 7 -> classroomRequest();
                case 8 -> save();
                case 9 -> traceSession();
                case 0 -> System.out.println("Goodbye.");
                default -> System.out.println("Unknown option: " + choice);
            }
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("==================================================");
        System.out.println(" DEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM");
        System.out.println(" Software Engineering Department");
        System.out.println("==================================================");
        System.out.println("1. Load input data (folder: " + dataFolder + ")");
        System.out.println("2. Generate timetable automatically");
        System.out.println("3. View timetable by year group");
        System.out.println("4. View all scheduled sessions");
        System.out.println("5. View unscheduled sessions");
        System.out.println("6. Modify / remove an assignment");
        System.out.println("7. Generate classroom request email");
        System.out.println("8. Save timetable to file");
        System.out.println("9. Show decision trace for a session");
        System.out.println("0. Exit");
        System.out.println("--------------------------------------------------");
        System.out.print("Select an option: ");
    }

    private static void loadData() {
        System.out.println("=== LOAD INPUT DATA ===");
        data = new DataLoader().loadAll(dataFolder);
        generated = false;
        for (String s : data.getSummary()) System.out.println(s);
        List<String> warnings = data.getWarnings();
        if (!warnings.isEmpty()) {
            System.out.println("WARNINGS:");
            for (String w : warnings) System.out.println("  " + w);
        }
        System.out.println("Data loaded with " + warnings.size() + " warning(s).");
    }

    private static void generate() {
        if (data == null) {
            System.out.println("Load the input data first (option 1).");
            return;
        }
        if (data.isEmpty()) {
            System.out.println("No courses or rooms were loaded; check the warnings of option 1.");
            return;
        }
        System.out.println("=== AUTOMATIC TIMETABLE GENERATION ===");
        scheduler.generate(data);
        for (String s : scheduler.getLog()) System.out.println(s);
        System.out.println("--------------------------------------------------");
        System.out.println(scheduler.summaryLine());
        System.out.println("--------------------------------------------------");
        generated = true;
    }

    private static boolean ready() {
        if (!generated) System.out.println("Generate the timetable first (option 2).");
        return generated;
    }

    private static void viewYear() {
        if (!ready()) return;
        System.out.print("Year group (1-4): ");
        String text = readLine();
        int year;
        try {
            year = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            year = -1;
        }
        if (year < 1 || year > 4) {
            System.out.println("Year group must be 1, 2, 3 or 4.");
            return;
        }
        System.out.print(printer.yearGrid(scheduler.getTimetable(), scheduler.getUnassigned(), year));
    }

    private static void save() {
        if (!ready()) return;
        try {
            var file = Paths.get("output", "timetable.txt");
            printer.save(file, scheduler.getTimetable(), scheduler.getUnassigned(), scheduler.getSoftWarnings(),
                    scheduler.summaryLine());
            var csv = Paths.get("output", "timetable.csv");
            printer.saveCsv(csv, scheduler.getTimetable());
            System.out.println("Saved to " + file + " and " + csv);
        } catch (IOException e) {
            System.out.println("Could not save the timetable: " + e.getMessage());
        }
    }

    private static void traceSession() {
        if (!ready()) return;
        System.out.print("Session ID (e.g. SENG203-T): ");
        String id = readLine().toUpperCase();
        for (Session s : data.getSessions()) {
            if (s.getId().equals(id)) {
                System.out.println("=== DECISION TRACE " + id + " (" + s.getHours() + " h, " + s.getStudents()
                        + " students, Year " + s.getYear() + ", " + s.getInstructor().getName() + ") ===");
                List<String> rejected = scheduler.getTrace(s);
                for (String r : rejected) System.out.println("  " + r);
                Assignment a = scheduler.getTimetable().find(s);
                if (a != null) {
                    System.out.println("  ASSIGNED: " + a + " after " + rejected.size() + " rejected or skipped candidates");
                } else {
                    for (UnassignedSession u : scheduler.getUnassigned()) {
                        if (u.getSession() == s) System.out.println("  UNASSIGNED (" + u.problemLabel() + "): " + u.getReason());
                    }
                }
                return;
            }
        }
        System.out.println("Session " + id + " not found.");
    }

    // ------------------------------------------------------------------ option 5
    private static void viewUnscheduled() {
        if (!ready()) return;
        System.out.print(printer.unscheduled(scheduler.getUnassigned()));
        System.out.println();
        System.out.print(printer.softWarnings(scheduler.getSoftWarnings()));
    }

    // ------------------------------------------------------------------ option 6
    private static void modify() {
        if (!ready()) return;
        TimetableEditor editor = new TimetableEditor(scheduler.getTimetable(), scheduler.getUnassigned());
        System.out.println("=== MODIFY AN ASSIGNMENT ===");
        System.out.println("1. Move an assignment");
        System.out.println("2. Remove an assignment");
        System.out.println("3. Place an unscheduled session");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        String choice = readLine();
        switch (choice) {
            case "1" -> moveAssignment(editor);
            case "2" -> removeAssignment(editor);
            case "3" -> placeUnscheduled(editor);
            case "0" -> { }
            default -> System.out.println("Unknown choice: " + choice);
        }
    }

    private static void moveAssignment(TimetableEditor editor) {
        System.out.print("Session to modify: ");
        Session s = findSession(readLine());
        if (s == null) return;
        Assignment current = scheduler.getTimetable().find(s);
        if (current == null) {
            System.out.println(s.getId() + " is not in the timetable; use \"Place an unscheduled session\".");
            return;
        }
        System.out.println("Current assignment: " + current.rangeText() + ", " + current.getRoom().getId());
        askAndApply(editor, s, "The current assignment is kept.");
    }

    private static void removeAssignment(TimetableEditor editor) {
        System.out.print("Session to remove: ");
        Session s = findSession(readLine());
        if (s == null) return;
        Assignment current = scheduler.getTimetable().find(s);
        if (current == null) {
            System.out.println(s.getId() + " is not in the timetable.");
            return;
        }
        System.out.print("Remove " + current + "? (y/n): ");
        if (yes(readLine())) {
            editor.remove(s);
            System.out.println("Removed. " + s.getId() + " is now listed under option 5 as REMOVED.");
        } else {
            System.out.println("Nothing changed.");
        }
    }

    private static void placeUnscheduled(TimetableEditor editor) {
        List<UnassignedSession> list = scheduler.getUnassigned();
        if (list.isEmpty()) {
            System.out.println("There are no unscheduled sessions.");
            return;
        }
        System.out.println("Unscheduled sessions:");
        for (UnassignedSession u : list) {
            System.out.println("  " + u.getSession().getId() + " (" + u.problemLabel() + ")");
        }
        System.out.print("Session to place: ");
        Session s = findSession(readLine());
        if (s == null) return;
        if (scheduler.getTimetable().find(s) != null) {
            System.out.println(s.getId() + " is already in the timetable; use \"Move an assignment\".");
            return;
        }
        askAndApply(editor, s, "The session stays unscheduled.");
    }

    /** Asks for day, start and room until a change is applied or the coordinator stops (Screen 6). */
    private static void askAndApply(TimetableEditor editor, Session s, String keptMessage) {
        while (true) {
            System.out.print("New day (Mon-Fri): ");
            int day = TimeSlot.parseDay(readLine());
            System.out.print("New start time   : ");
            String startText = readLine();
            System.out.print("New room         : ");
            Room room = data.getRooms().get(readLine().toUpperCase());
            int start;
            try {
                start = TimeSlot.parseHour(startText);
            } catch (IllegalArgumentException e) {
                start = -1;
            }
            if (day < 0 || start < 0 || room == null) {
                System.out.println("Invalid input: " + (day < 0 ? "day must be Mon-Fri. " : "")
                        + (start < 0 ? "start must be an hour 09-16. " : "") + (room == null ? "room not found." : ""));
            } else {
                System.out.println();
                System.out.println("Checking hard constraints...");
                TimetableEditor.Check check = editor.check(s, day, start, room);
                if (!check.isAllowed()) {
                    System.out.println("  [X] " + check.getHard());
                    System.out.println("Modification REJECTED. " + keptMessage);
                } else {
                    System.out.println("  [OK] All hard constraints satisfied.");
                    boolean apply = true;
                    if (!check.getSoft().isEmpty()) {
                        for (Violation v : check.getSoft()) System.out.println("  [!] " + v);
                        System.out.print("Apply the change anyway? (y/n): ");
                        apply = yes(readLine());
                    }
                    if (apply) {
                        Assignment a = editor.apply(s, day, start, room);
                        System.out.println();
                        System.out.println("Assignment updated: " + s.getId() + " -> " + a.rangeText() + ", " + room.getId());
                        return;
                    }
                    System.out.println("Change not applied. " + keptMessage);
                }
            }
            System.out.println();
            System.out.print("Try another option? (y/n): ");
            if (!yes(readLine())) return;
        }
    }

    // ------------------------------------------------------------------ option 7
    private static void classroomRequest() {
        if (!ready()) return;
        System.out.println("=== CLASSROOM REQUEST ===");
        List<Session> sessions = ClassroomRequest.noRoomSessions(scheduler.getUnassigned());
        if (sessions.isEmpty()) {
            System.out.println("No session is waiting for a room (no NO ROOM problems).");
            return;
        }
        ClassroomRequest request = new ClassroomRequest();
        System.out.println("Sessions without a suitable room:");
        for (int i = 0; i < sessions.size(); i++) {
            Session s = sessions.get(i);
            System.out.println("  " + (i + 1) + ". " + s.getId() + " (Year " + s.getYear() + ", " + s.getStudents()
                    + " students, " + s.getRequiredRoomType().getLabel() + ", " + s.getHours() + " h)");
        }
        System.out.print("Select a session: ");
        int index;
        try {
            index = Integer.parseInt(readLine()) - 1;
        } catch (NumberFormatException e) {
            index = -1;
        }
        if (index < 0 || index >= sessions.size()) {
            System.out.println("Please choose a number from the list.");
            return;
        }
        Session s = sessions.get(index);
        TimeSlot slot = request.suggestTime(s, scheduler.getTimetable());
        if (slot == null) {
            System.out.println("No time found when the year group and the instructor are both free.");
        } else {
            System.out.println("Suggested time (year group and instructor both free): "
                    + TimeSlot.DAY_NAMES[slot.getDay()] + " " + TimeSlot.hourText(slot.getStartHour()) + "-"
                    + TimeSlot.hourText(slot.getStartHour() + s.getHours()));
        }
        String email = request.emailDraft(s, slot);
        System.out.println();
        System.out.println("------------------- EMAIL DRAFT -------------------");
        System.out.print(email);
        System.out.println("---------------------------------------------------");
        System.out.print("Save this email to a file? (y/n): ");
        if (yes(readLine())) {
            try {
                System.out.println("Saved to " + request.save(s, email));
            } catch (IOException e) {
                System.out.println("Could not save the email: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ helpers
    private static Session findSession(String id) {
        String wanted = id.trim().toUpperCase();
        for (Session s : data.getSessions()) {
            if (s.getId().equals(wanted)) return s;
        }
        System.out.println("Session \"" + id + "\" not found. Use an ID such as SENG203-L.");
        return null;
    }

    private static boolean yes(String answer) {
        return answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes");
    }
}
