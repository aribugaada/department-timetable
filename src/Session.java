/**
 * One teaching block to schedule, e.g. SENG101-T (3 h theory) or SENG101-L (2 h lab).
 * Mandatory special requests fix its start time (HC-08) or its room; preferred requests
 * only guide the search and produce a warning when they cannot be met.
 */
public class Session {
    private final Course course;
    private final SessionType type;
    private final int hours;
    private TimeSlot fixedStart;          // mandatory fixed time, or null
    private Room requiredRoom;            // mandatory room, or null
    private TimeSlot preferredStart;      // preferred time, or null
    private Room preferredRoom;           // preferred room, or null
    private boolean labMayPrecedeTheory;  // special request: SC-01 does not apply

    public Session(Course course, SessionType type, int hours) {
        this.course = course;
        this.type = type;
        this.hours = hours;
    }

    public String getId() { return course.getCode() + "-" + type.getSuffix(); }
    public Course getCourse() { return course; }
    public SessionType getType() { return type; }
    public int getHours() { return hours; }
    public int getYear() { return course.getYear(); }
    public int getStudents() { return course.getStudents(); }
    public Instructor getInstructor() { return course.getInstructor(); }
    public RoomType getRequiredRoomType() { return type.getRoomType(); }
    public boolean isLab() { return type == SessionType.LAB; }

    /** The other block of the same course (theory for a lab, lab for a theory), or null. */
    public Session getPartner() {
        return course.getSession(isLab() ? SessionType.THEORY : SessionType.LAB);
    }

    public TimeSlot getFixedStart() { return fixedStart; }
    public void setFixedStart(TimeSlot fixedStart) { this.fixedStart = fixedStart; }
    public boolean hasFixedTime() { return fixedStart != null; }

    public Room getRequiredRoom() { return requiredRoom; }
    public void setRequiredRoom(Room requiredRoom) { this.requiredRoom = requiredRoom; }

    public TimeSlot getPreferredStart() { return preferredStart; }
    public void setPreferredStart(TimeSlot preferredStart) { this.preferredStart = preferredStart; }

    public Room getPreferredRoom() { return preferredRoom; }
    public void setPreferredRoom(Room preferredRoom) { this.preferredRoom = preferredRoom; }

    public boolean isLabMayPrecedeTheory() { return labMayPrecedeTheory; }
    public void setLabMayPrecedeTheory(boolean value) { this.labMayPrecedeTheory = value; }

    @Override
    public String toString() { return getId(); }
}
