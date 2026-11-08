/**
 * One teaching block of a course, e.g. SENG201-T (3 h theory) or SENG201-L (2 h lab).
 * A block is always placed in consecutive slots of one day, in one room.
 */
public class Session {
    private final Course course;
    private final SessionType type;
    private final int hours;
    private Room requiredRoom;          // special request: must use this room
    private boolean requiredRoomMandatory;
    private TimeSlot fixedSlot;         // special request: must be at this time
    private boolean fixedMandatory;

    public Session(Course course, SessionType type, int hours) {
        this.course = course;
        this.type = type;
        this.hours = hours;
    }

    /** "SENG201-T" */
    public String getId() {
        return course.getCode() + "-" + type.getSuffix();
    }

    public Course getCourse() {
        return course;
    }

    public SessionType getType() {
        return type;
    }

    public int getHours() {
        return hours;
    }

    public int getStudents() {
        return course.getStudents();
    }

    public int getYearGroup() {
        return course.getYearGroup();
    }

    public Instructor getInstructor() {
        return course.getInstructor();
    }

    public RoomType getRequiredRoomType() {
        return type == SessionType.LAB ? RoomType.LABORATORY : course.getTheoryRoomType();
    }

    public Room getRequiredRoom() {
        return requiredRoom;
    }

    public boolean isRequiredRoomMandatory() {
        return requiredRoomMandatory;
    }

    public void setRequiredRoom(Room room, boolean mandatory) {
        this.requiredRoom = room;
        this.requiredRoomMandatory = mandatory;
    }

    public TimeSlot getFixedSlot() {
        return fixedSlot;
    }

    public boolean isFixedMandatory() {
        return fixedMandatory;
    }

    public void setFixedSlot(TimeSlot slot, boolean mandatory) {
        this.fixedSlot = slot;
        this.fixedMandatory = mandatory;
    }

    public boolean hasFixedTime() {
        return fixedSlot != null;
    }

    /** "SENG201 - Object-Oriented Programming (Laboratory)" */
    public String describe() {
        return course.getCode() + " - " + course.getTitle()
                + (type == SessionType.LAB ? " (Laboratory)" : " (Theory)");
    }

    @Override
    public String toString() {
        return getId();
    }
}
