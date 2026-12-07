/** A classroom or laboratory with a capacity (HC-05), a type (HC-06) and unavailable periods (HC-09). */
public class Room {
    private final String id;
    private final RoomType type;
    private final int capacity;
    private final WeeklyAvailability availability = new WeeklyAvailability();

    public Room(String id, RoomType type, int capacity) {
        this.id = id;
        this.type = type;
        this.capacity = capacity;
    }

    public String getId() { return id; }
    public RoomType getType() { return type; }
    public int getCapacity() { return capacity; }
    public WeeklyAvailability getAvailability() { return availability; }

    /** HC-06 and HC-05 together: right type and enough seats. */
    public boolean isSuitableFor(Session session) {
        return type == session.getRequiredRoomType() && capacity >= session.getStudents();
    }

    /** HC-09: the room is open for every hour of the block. */
    public boolean isAvailable(int day, int start, int hours) {
        return availability.isAvailable(day, start, hours);
    }

    @Override
    public String toString() { return id; }
}
