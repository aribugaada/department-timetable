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
                case 5 -> { if (ready()) System.out.print(printer.unscheduled(scheduler.getUnassigned())); }
                case 6 -> System.out.println("Modify / remove an assignment: planned for Code v5.");
                case 7 -> System.out.println("Classroom request email: planned for Code v6.");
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
            printer.save(file, scheduler.getTimetable(), scheduler.getUnassigned(), scheduler.summaryLine());
            System.out.println("Saved to " + file);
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
                for (String r : rejected) System.out.println("  rejected: " + r);
                Assignment a = scheduler.getTimetable().find(s);
                if (a != null) {
                    System.out.println("  ASSIGNED: " + a + " after " + rejected.size() + " rejected candidates");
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
}
