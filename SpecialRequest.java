/** One line of constraints.txt: a fixed time or a required room for a course session. */
public class SpecialRequest {
    public enum Kind { FIXED_TIME, REQUIRED_ROOM }

    private final Session session;
    private final Kind kind;
    private final String value;
    private final boolean mandatory;

    public SpecialRequest(Session session, Kind kind, String value, boolean mandatory) {
        this.session = session;
        this.kind = kind;
        this.value = value;
        this.mandatory = mandatory;
    }

    public Session getSession() { return session; }
    public Kind getKind() { return kind; }
    public String getValue() { return value; }
    public boolean isMandatory() { return mandatory; }

    @Override
    public String toString() {
        return session.getId() + " " + kind + " " + value + (mandatory ? " (mandatory)" : " (preferred)");
    }
}
