/**
 * One teaching block to schedule, e.g. SENG101-T (3 h theory) or SENG101-L (2 h lab).
 * Special requests can fix its start time (HC-08) or require a specific room.
 */
public class Session {
    private final Course course;
    private final SessionType type;
    private final int hours;
    private TimeSlot fixedStart;      // mandatory fixed time, or null
    private Room requiredRoom;        // mandatory room, or null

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

    public TimeSlot getFixedStart() { return fixedStart; }
    public void setFixedStart(TimeSlot fixedStart) { this.fixedStart = fixedStart; }
    public boolean hasFixedTime() { return fixedStart != null; }

    public Room getRequiredRoom() { return requiredRoom; }
    public void setRequiredRoom(Room requiredRoom) { this.requiredRoom = requiredRoom; }

    @Override
    public String toString() { return getId(); }
}
