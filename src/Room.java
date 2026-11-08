import java.util.ArrayList;
import java.util.List;

/**
 * A classroom or laboratory with a capacity and unavailable periods (HC-05, HC-06, HC-09).
 */
public class Room {
    private final String id;
    private final RoomType type;
    private final int capacity;
    private final List<TimeSlot> unavailableSlots = new ArrayList<>();

    public Room(String id, RoomType type, int capacity) {
        this.id = id;
        this.type = type;
        this.capacity = capacity;
    }

    public String getId() {
        return id;
    }

    public RoomType getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<TimeSlot> getUnavailableSlots() {
        return unavailableSlots;
    }

    public void addUnavailable(TimeSlot slot) {
        unavailableSlots.add(slot);
    }

    /** HC-05 and HC-06: right type and enough seats for the session. */
    public boolean isSuitableFor(Session session) {
        return type == session.getRequiredRoomType() && capacity >= session.getStudents();
    }

    /** HC-09: true if the room is open for the whole block. */
    public boolean isAvailable(TimeSlot slot) {
        for (TimeSlot u : unavailableSlots) {
            if (u.overlaps(slot)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return id;
    }
}
