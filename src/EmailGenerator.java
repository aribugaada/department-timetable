import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * Classroom request for a session without a suitable room (Section 3.10, Screen 7).
 * The email is only drafted and saved to a text file; nothing is sent.
 */
public class EmailGenerator {
    private final ConstraintChecker checker;

    public EmailGenerator(ConstraintChecker checker) {
        this.checker = checker;
    }

    /**
     * First time at which the year group and the instructor are both free (all time rules pass).
     * For a fixed-time session this is its fixed time. Returns null if there is no such time.
     */
    public TimeSlot suggestTime(Session s) {
        if (s.hasFixedTime()) {
            return s.getFixedSlot();
        }
        List<TimeSlot> slots = Scheduler.allSlots(s.getHours());
        // first choice: no hard problem and no SC-01 / SC-02 / SC-03 warning
        for (TimeSlot slot : slots) {
            if (checker.checkTime(s, slot).isEmpty() && !hasTimeWarning(checker.checkSoft(s, slot, null))) {
                return slot;
            }
        }
        for (TimeSlot slot : slots) {
            if (checker.checkTime(s, slot).isEmpty()) {
                return slot;
            }
        }
        return null;
    }

    private boolean hasTimeWarning(List<Violation> soft) {
        for (Violation v : soft) {
            if (v.getCode().startsWith("SC-")) {
                return true;
            }
        }
        return false;
    }

    public String subject(Session s) {
        return "Classroom Request - " + s.getCourse().getCode();
    }

    public String draft(Session s, TimeSlot time) {
        String roomType = s.getRequiredRoomType() == RoomType.LABORATORY ? "Computer Laboratory" : "Classroom";
        String when = time == null ? "Any available time (to be agreed)"
                : time.getDay().getFullName() + ", " + TimeSlot.hourText(time.getStartHour()) + "-" + TimeSlot.hourText(time.getEndHour());
        return "Subject: " + subject(s) + "\n\n"
                + "Dear Student Affairs Office,\n\n"
                + "We are preparing the department course timetable for the upcoming semester.\n"
                + "A suitable classroom could not be assigned for the following session:\n\n"
                + "Course: " + s.describe() + "\n"
                + "Year Group: " + s.getYearGroup() + "\n"
                + "Number of Students: " + s.getStudents() + "\n"
                + "Required Room Type: " + roomType + "\n"
                + "Duration: " + s.getHours() + " hours (consecutive)\n"
                + "Preferred Time: " + when + "\n\n"
                + "We kindly request your assistance in identifying an available room\n"
                + "that meets these requirements.\n\n"
                + "Best regards,\n"
                + "Department Timetable Coordinator\n";
    }

    /** Saves the draft as output/classroom_request_SENG201.txt (lab: ..._SENG201-L.txt). Returns the path. */
    public String save(Session s, String text, String folder) throws IOException {
        File dir = new File(folder);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("cannot create folder " + folder);
        }
        File file = new File(dir, "classroom_request_" + s.getId() + ".txt");
        try (PrintWriter out = new PrintWriter(file)) {
            out.print(text);
        }
        return file.getPath();
    }
}
