import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Console user interface: the main menu (Screen 1) and one method per menu option.
 * Start from the project folder:  java -cp out Main   (optional argument: data folder)
 */
public class Main {
    private static final String LINE = "==================================================";
    private static final String OUTPUT_FOLDER = "output";

    private final Scanner in = new Scanner(System.in);
    private final DataStore store = new DataStore();
    private final Timetable timetable = new Timetable();
    private final Scheduler scheduler = new Scheduler(store, timetable);
    private final ConstraintChecker checker = scheduler.getChecker();
    private final TimetablePrinter printer = new TimetablePrinter(timetable);
    private final EmailGenerator emails = new EmailGenerator(checker);
    private String dataFolder;
    private boolean loaded = false;

    public Main(String dataFolder) {
        this.dataFolder = dataFolder;
    }

    public static void main(String[] args) {
        new Main(args.length > 0 ? args[0] : "data").run();
    }

    public void run() {
        while (true) {
            printMenu();
            String choice = ask("Select an option: ");
            if (choice == null) {
                return; // end of input
            }
            switch (choice) {
                case "1": loadData(); break;
                case "2": generate(); break;
                case "3": viewYear(); break;
                case "4": viewAll(); break;
                case "5": viewUnscheduled(); break;
                case "6": modify(); break;
                case "7": classroomRequest(); break;
                case "8": save(); break;
                case "0":
                    System.out.println("Goodbye.");
                    return;
                default:
                    System.out.println("Invalid option \"" + choice + "\". Please enter a number from 0 to 8.");
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println(LINE);
        System.out.println("   DEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM");
        System.out.println("          Software Engineering Department");
        System.out.println(LINE);
        System.out.println(" 1. Load input data");
        System.out.println(" 2. Generate timetable automatically");
        System.out.println(" 3. View timetable by year group");
        System.out.println(" 4. View all scheduled sessions");
        System.out.println(" 5. View unscheduled sessions and warnings");
        System.out.println(" 6. Modify / remove an assignment");
        System.out.println(" 7. Generate classroom request email");
        System.out.println(" 8. Save timetable to file");
        System.out.println(" 0. Exit");
        System.out.println("--------------------------------------------------");
    }

    // ------------------------------------------------------------- option 1

    private void loadData() {
        System.out.println("=== LOAD INPUT DATA ===");
        String folder = ask("Data folder [" + dataFolder + "]: ");
        if (folder != null && !folder.isEmpty()) {
            dataFolder = folder;
        }
        DataLoader loader = new DataLoader(store);
        loaded = loader.loadAll(dataFolder);
        timetable.clear();
        for (String m : loader.getMessages()) {
            System.out.println(m);
        }
        if (!loader.getWarnings().isEmpty()) {
            System.out.println("\nWARNINGS:");
            for (String w : loader.getWarnings()) {
                System.out.println("  " + w);
            }
        }
        System.out.println();
        if (loaded) {
            System.out.println("Data loaded with " + loader.getWarnings().size() + " warning(s).");
        } else {
            System.out.println("Not enough data to build a timetable: at least one course and one room are needed.");
        }
        pause();
    }

    // ------------------------------------------------------------- option 2

    private void generate() {
        if (!requireData()) {
            return;
        }
        System.out.println("=== AUTOMATIC TIMETABLE GENERATION ===");
        scheduler.generate();
        for (String line : scheduler.getLog()) {
            System.out.println(line);
        }
        printSummary();
        pause();
    }

    private void printSummary() {
        int total = store.getAllSessions().size();
        int warnings = 0;
        for (List<Violation> list : timetable.getWarnings().values()) {
            warnings += list.size();
        }
        System.out.println("\n--------------------------------------------------");
        System.out.printf("SUMMARY Total sessions: %d | Scheduled: %d | Unscheduled: %d | Warnings: %d%n",
                total, timetable.getAssignments().size(), timetable.getUnscheduled().size(), warnings);
        System.out.println("--------------------------------------------------");
    }

    // ---------------------------------------------------------- options 3-5

    private void viewYear() {
        if (!requireTimetable()) {
            return;
        }
        Integer year = askInt("Year group (1-4): ", 1, 4);
        if (year != null) {
            System.out.println(printer.yearGrid(year));
        }
        pause();
    }

    private void viewAll() {
        if (!requireTimetable()) {
            return;
        }
        System.out.println(printer.allSessions());
        pause();
    }

    private void viewUnscheduled() {
        if (!requireTimetable()) {
            return;
        }
        System.out.println(printer.unscheduledReport());
        pause();
    }

    // ------------------------------------------------------------- option 6

    private void modify() {
        if (!requireTimetable()) {
            return;
        }
        System.out.println("=== MODIFY AN ASSIGNMENT ===");
        String id = ask("Session to modify (e.g. SENG203-L): ");
        Session s = store.findSession(id);
        if (s == null) {
            System.out.println("Session \"" + id + "\" does not exist.");
            pause();
            return;
        }
        Assignment current = timetable.getAssignment(s);
        System.out.println("Current assignment: " + (current == null ? "not scheduled" : current.getSlot() + ", " + current.getRoom()));
        String action = ask("1. Move / assign   2. Remove   0. Back : ");
        if ("2".equals(action)) {
            if (current == null) {
                System.out.println("The session is not scheduled, nothing to remove.");
            } else if ("y".equalsIgnoreCase(ask("Remove " + s.getId() + " from " + current.getSlot() + "? (y/n): "))) {
                timetable.markUnscheduled(new UnscheduledSession(s, UnscheduledSession.ProblemType.CONSTRAINT,
                        "Removed by the coordinator"));
                System.out.println("Assignment removed. " + s.getId() + " is now unscheduled.");
            }
            pause();
            return;
        }
        if (!"1".equals(action)) {
            return;
        }
        while (true) {
            if (tryMove(s)) {
                break;
            }
            if (!"y".equalsIgnoreCase(ask("Try another option? (y/n): "))) {
                break;
            }
        }
        pause();
    }

    /** One modification attempt. Returns true if the change was applied. */
    private boolean tryMove(Session s) {
        Day day = Day.parse(ask("New day (Mon-Fri): "));
        if (day == null) {
            System.out.println("Invalid day. Use Mon, Tue, Wed, Thu or Fri.");
            return false;
        }
        Integer start = askInt("New start time (9-" + (TimeSlot.LAST_HOUR - s.getHours()) + "): ", 0, 24);
        if (start == null) {
            return false;
        }
        String roomId = ask("New room: ");
        Room room = roomId == null ? null : store.findRoom(roomId);
        if (room == null) {
            System.out.println("Room \"" + roomId + "\" does not exist.");
            return false;
        }
        TimeSlot slot = new TimeSlot(day, start, s.getHours());

        System.out.println("\nChecking hard constraints...");
        List<Violation> hard = checker.checkHard(s, slot, room);
        if (!hard.isEmpty()) {
            for (Violation v : hard) {
                System.out.println("  [X] " + v);
            }
            System.out.println("Modification REJECTED. The current assignment is kept.\n");
            return false;
        }
        System.out.println("  [OK] All hard constraints satisfied.");
        List<Violation> soft = checker.checkSoft(s, slot, room);
        for (Violation v : soft) {
            System.out.println("  [!] " + v);
        }
        if (!soft.isEmpty() && !"y".equalsIgnoreCase(ask("Apply the change anyway? (y/n): "))) {
            System.out.println("Change cancelled.");
            return true;
        }
        timetable.assign(s, slot, room, soft);
        System.out.println("\nAssignment updated: " + s.getId() + " -> " + slot + ", " + room.getId());
        return true;
    }

    // ------------------------------------------------------------- option 7

    private void classroomRequest() {
        if (!requireTimetable()) {
            return;
        }
        System.out.println("=== CLASSROOM REQUEST ===");
        List<Session> noRoom = new ArrayList<>();
        for (UnscheduledSession u : timetable.getUnscheduled()) {
            if (u.getProblemType() == UnscheduledSession.ProblemType.NO_ROOM) {
                noRoom.add(u.getSession());
            }
        }
        if (noRoom.isEmpty()) {
            System.out.println("Every session has a suitable room. No classroom request is needed.");
            System.out.println("(Sessions blocked by other constraints are listed in option 5.)");
            pause();
            return;
        }
        System.out.println("Sessions without a suitable room:");
        for (int i = 0; i < noRoom.size(); i++) {
            Session s = noRoom.get(i);
            System.out.printf("  %d. %s (Year %d, %d students, %s, %d h)%n", i + 1, s.getId(), s.getYearGroup(),
                    s.getStudents(), s.getRequiredRoomType().getLabel(), s.getHours());
        }
        Integer pick = askInt("Select a session: ", 1, noRoom.size());
        if (pick == null) {
            return;
        }
        Session s = noRoom.get(pick - 1);
        TimeSlot time = emails.suggestTime(s);
        System.out.println("Suggested time (year group and instructor both free): "
                + (time == null ? "none found" : time.getDay().getFullName() + " "
                + TimeSlot.hourText(time.getStartHour()) + "-" + TimeSlot.hourText(time.getEndHour())));
        String text = emails.draft(s, time);
        System.out.println("\n------------------- EMAIL DRAFT -------------------");
        System.out.print(text);
        System.out.println("---------------------------------------------------");
        if ("y".equalsIgnoreCase(ask("Save this email to a file? (y/n): "))) {
            try {
                System.out.println("Saved to " + emails.save(s, text, OUTPUT_FOLDER));
            } catch (IOException e) {
                System.out.println("Could not save the email: " + e.getMessage());
            }
        }
        pause();
    }

    // ------------------------------------------------------------- option 8

    private void save() {
        if (!requireTimetable()) {
            return;
        }
        try {
            System.out.println("Timetable saved to " + printer.saveToFiles(OUTPUT_FOLDER));
        } catch (IOException e) {
            System.out.println("Could not save the timetable: " + e.getMessage());
        }
        pause();
    }

    // ------------------------------------------------------------- helpers

    private boolean requireData() {
        if (!loaded) {
            System.out.println("Please load the input data first (option 1).");
            pause();
            return false;
        }
        return true;
    }

    private boolean requireTimetable() {
        if (!requireData()) {
            return false;
        }
        if (timetable.isEmpty()) {
            System.out.println("No timetable yet. Please generate it first (option 2).");
            pause();
            return false;
        }
        return true;
    }

    /** Reads one line; returns null at end of input. */
    private String ask(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) {
            System.out.println();
            return null;
        }
        return in.nextLine().trim();
    }

    /** Reads a whole number in [min, max]; prints a message and returns null if invalid. */
    private Integer askInt(String prompt, int min, int max) {
        String text = ask(prompt);
        if (text == null) {
            return null;
        }
        try {
            int v = Integer.parseInt(text);
            if (v < min || v > max) {
                System.out.println("Please enter a number from " + min + " to " + max + ".");
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            System.out.println("\"" + text + "\" is not a number.");
            return null;
        }
    }

    private void pause() {
        ask("Press Enter to return to the main menu...");
    }
}
