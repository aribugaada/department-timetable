/** A scheduled session: day, start hour and room. The block covers [start, start + hours). */
public class Assignment {
    private final Session session;
    private final int day;
    private final int startHour;
    private final Room room;

    public Assignment(Session session, int day, int startHour, Room room) {
        this.session = session;
        this.day = day;
        this.startHour = startHour;
        this.room = room;
    }

    public Session getSession() { return session; }
    public int getDay() { return day; }
    public int getStartHour() { return startHour; }
    public int getEndHour() { return startHour + session.getHours(); }
    public Room getRoom() { return room; }

    public boolean covers(int d, int hour) {
        return d == day && hour >= startHour && hour < getEndHour();
    }

    @Override
    public String toString() {
        return session.getId() + " " + TimeSlot.rangeText(day, startHour, session.getHours()) + " " + room.getId();
    }
}
