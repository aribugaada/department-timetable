/**
 * One line of constraints.txt.
 *   FIXED_TIME         value "Day HH"   mandatory: HC-08; preferred: tried first, warning otherwise
 *   REQUIRED_ROOM      value room id    mandatory: only that room; preferred: tried first, warning otherwise
 *   LAB_BEFORE_THEORY  value "-"        the laboratory may exceptionally precede theory (SC-01 off)
 */
public class SpecialRequest {
    public enum Kind { FIXED_TIME, REQUIRED_ROOM, LAB_BEFORE_THEORY }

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
