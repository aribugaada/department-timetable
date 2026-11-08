import java.util.ArrayList;
import java.util.List;

/**
 * A course of the curriculum (Section 3.1). It produces one theory session and/or one lab session.
 */
public final class Course {
    private final String code;
    private final String title;
    private final int yearGroup;
    private final Instructor instructor;
    private final int theoryHours;
    private final int labHours;
    private final int students;
    private final RoomType theoryRoomType;   // normally CLASSROOM; lab blocks always need a LABORATORY
    private boolean labMayPrecedeTheory;     // special request (SC-01 exception)
    private final List<Session> sessions = new ArrayList<>();

    public Course(String code, String title, int yearGroup, Instructor instructor,
                  int theoryHours, int labHours, int students, RoomType theoryRoomType) {
        this.code = code;
        this.title = title;
        this.yearGroup = yearGroup;
        this.instructor = instructor;
        this.theoryHours = theoryHours;
        this.labHours = labHours;
        this.students = students;
        this.theoryRoomType = theoryRoomType;
        createSessions();
    }

    /** One block for theory hours and one for lab hours; a block of 0 hours is not created. */
    private void createSessions() {
        if (theoryHours > 0) {
            sessions.add(new Session(this, SessionType.THEORY, theoryHours));
        }
        if (labHours > 0) {
            sessions.add(new Session(this, SessionType.LAB, labHours));
        }
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public int getYearGroup() {
        return yearGroup;
    }

    public Instructor getInstructor() {
        return instructor;
    }

    public int getTheoryHours() {
        return theoryHours;
    }

    public int getLabHours() {
        return labHours;
    }

    public int getStudents() {
        return students;
    }

    public RoomType getTheoryRoomType() {
        return theoryRoomType;
    }

    public List<Session> getSessions() {
        return sessions;
    }

    public boolean isLabMayPrecedeTheory() {
        return labMayPrecedeTheory;
    }

    public void setLabMayPrecedeTheory(boolean value) {
        this.labMayPrecedeTheory = value;
    }

    /** The session of the given type, or null if this course has none. */
    public Session getSession(SessionType type) {
        for (Session s : sessions) {
            if (s.getType() == type) {
                return s;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return code + " " + title;
    }
}
