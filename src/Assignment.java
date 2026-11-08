/**
 * A scheduled session: which session, when and where.
 */
public class Assignment {
    private final Session session;
    private final TimeSlot slot;
    private final Room room;

    public Assignment(Session session, TimeSlot slot, Room room) {
        this.session = session;
        this.slot = slot;
        this.room = room;
    }

    public Session getSession() {
        return session;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public Room getRoom() {
        return room;
    }

    @Override
    public String toString() {
        return session.getId() + " " + slot + " " + room.getId();
    }
}
