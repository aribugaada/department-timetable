/**
 * A special scheduling request read from constraints.txt (Section 3.6).
 * Example line: MANDATORY; SENG301-T; FIXED_TIME; Wed 13-16
 */
public class SpecialRequest {
    /** The request types the system supports. */
    public enum Type { FIXED_TIME, ROOM, INSTRUCTOR_UNAVAILABLE, LAB_BEFORE_THEORY }

    private final Type type;
    private final boolean mandatory;
    private final String target;   // course code, or session id such as SENG401-L
    private final String value;    // time, room id, or "-"
    private final int lineNumber;

    public SpecialRequest(Type type, boolean mandatory, String target, String value, int lineNumber) {
        this.type = type;
        this.mandatory = mandatory;
        this.target = target;
        this.value = value;
        this.lineNumber = lineNumber;
    }

    public Type getType() {
        return type;
    }

    public boolean isMandatory() {
        return mandatory;
    }

    public String getTarget() {
        return target;
    }

    public String getValue() {
        return value;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    @Override
    public String toString() {
        return (mandatory ? "MANDATORY " : "PREFERRED ") + target + " " + type + " " + value;
    }
}
