/** A teaching block is either theory (needs a classroom) or laboratory (needs a laboratory). */
public enum SessionType {
    THEORY("T", RoomType.CLASSROOM),
    LAB("L", RoomType.LABORATORY);

    private final String suffix;
    private final RoomType roomType;

    SessionType(String suffix, RoomType roomType) {
        this.suffix = suffix;
        this.roomType = roomType;
    }

    public String getSuffix() { return suffix; }
    public RoomType getRoomType() { return roomType; }

    /** Parses "T" / "L" (also "THEORY" / "LAB"); returns null if unknown. */
    public static SessionType parse(String text) {
        String t = text.trim().toUpperCase();
        if (t.equals("T") || t.equals("THEORY")) return THEORY;
        if (t.equals("L") || t.equals("LAB") || t.equals("LABORATORY")) return LAB;
        return null;
    }
}
