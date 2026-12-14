import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Classroom request management (Section 3.10): for a session with no suitable room, suggest a time
 * and draft a formal email to the Student Affairs Office. The email is only saved to a file, never sent.
 */
public class ClassroomRequest {

    /** Sessions that failed only because no room was suitable (problem type NO ROOM). */
    public static List<Session> noRoomSessions(List<UnassignedSession> unassigned) {
        List<Session> list = new ArrayList<>();
        for (UnassignedSession u : unassigned) {
            if (u.getProblemType() == UnassignedSession.ProblemType.NO_ROOM) list.add(u.getSession());
        }
        return list;
    }

    /**
     * First block, Mon..Fri from 09:00, where the year group and the instructor are both free and the
     * instructor is available. Times that respect SC-01 (lab after theory) and the instructor's preferred
     * times are tried first. Returns null if there is no such time.
     */
    public TimeSlot suggestTime(Session s, Timetable t) {
        Assignment theory = null;
        if (s.isLab() && !s.isLabMayPrecedeTheory() && s.getPartner() != null) theory = t.find(s.getPartner());
        TimeSlot fallback = null;
        for (int day = 0; day < TimeSlot.DAYS.length; day++) {
            for (int start = TimeSlot.FIRST_HOUR; start + s.getHours() <= TimeSlot.LAST_HOUR; start++) {
                if (!s.getInstructor().isAvailable(day, start, s.getHours())) continue;
                if (t.findInstructorClash(s.getInstructor(), day, start, s.getHours()) != null) continue;
                if (t.findYearClash(s.getYear(), day, start, s.getHours()) != null) continue;
                boolean afterTheory = theory == null || day > theory.getDay()
                        || (day == theory.getDay() && start >= theory.getEndHour());
                if (afterTheory && s.getInstructor().prefers(day, start, s.getHours())) return new TimeSlot(day, start);
                if (fallback == null) fallback = new TimeSlot(day, start);
            }
        }
        return fallback;
    }

    public String roomTypeText(Session s) {
        return s.isLab() ? "Computer Laboratory" : "Classroom";
    }

    /** The email text of Screen 7. */
    public String emailDraft(Session s, TimeSlot slot) {
        Course c = s.getCourse();
        String time = slot == null ? "Any time that suits the room"
                : TimeSlot.DAY_NAMES[slot.getDay()] + ", " + TimeSlot.hourText(slot.getStartHour()) + "-"
                  + TimeSlot.hourText(slot.getStartHour() + s.getHours());
        String nl = System.lineSeparator();
        return "Subject: Classroom Request - " + c.getCode() + nl
                + nl
                + "Dear Student Affairs Office," + nl
                + nl
                + "We are preparing the department course timetable for the upcoming semester." + nl
                + "A suitable classroom could not be assigned for the following session:" + nl
                + nl
                + "Course: " + c.getCode() + " - " + c.getTitle() + " (" + (s.isLab() ? "Laboratory" : "Theory") + ")" + nl
                + "Number of Students: " + s.getStudents() + nl
                + "Required Room Type: " + roomTypeText(s) + nl
                + "Duration: " + s.getHours() + " hours" + nl
                + "Preferred Time: " + time + nl
                + nl
                + "We kindly request your assistance in identifying an available room" + nl
                + "that meets these requirements." + nl
                + nl
                + "Best regards," + nl
                + "Department Timetable Coordinator" + nl;
    }

    /** Saves the draft as output/classroom_request_<course>.txt (theory sessions get the suffix -T). */
    public Path save(Session s, String email) throws IOException {
        String name = "classroom_request_" + s.getCourse().getCode() + (s.isLab() ? "" : "-T") + ".txt";
        Path file = Paths.get("output", name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, email);
        return file;
    }
}
