import java.util.ArrayList;
import java.util.List;

/**
 * A course of one year group. Its weekly theory hours and laboratory hours
 * become separate teaching blocks (sessions) that are scheduled without splitting.
 */
public class Course {
    private final String code;
    private final String title;
    private final int year;
    private final Instructor instructor;
    private final int theoryHours;
    private final int labHours;
    private final int students;
    private final List<Session> sessions = new ArrayList<>();

    public Course(String code, String title, int year, Instructor instructor,
                  int theoryHours, int labHours, int students) {
        this.code = code;
        this.title = title;
        this.year = year;
        this.instructor = instructor;
        this.theoryHours = theoryHours;
        this.labHours = labHours;
        this.students = students;
        if (theoryHours > 0) sessions.add(new Session(this, SessionType.THEORY, theoryHours));
        if (labHours > 0) sessions.add(new Session(this, SessionType.LAB, labHours));
    }

    public String getCode() { return code; }
    public String getTitle() { return title; }
    public int getYear() { return year; }
    public Instructor getInstructor() { return instructor; }
    public int getTheoryHours() { return theoryHours; }
    public int getLabHours() { return labHours; }
    public int getStudents() { return students; }
    public List<Session> getSessions() { return sessions; }

    /** Returns the theory or laboratory session of this course, or null. */
    public Session getSession(SessionType type) {
        for (Session s : sessions) {
            if (s.getType() == type) return s;
        }
        return null;
    }

    @Override
    public String toString() { return code + " " + title; }
}
