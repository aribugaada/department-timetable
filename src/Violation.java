/**
 * One broken rule. Hard violations (HC-xx, SR) block an assignment; soft ones (SC-xx) only give a warning.
 */
public class Violation {
    private final String code;
    private final String message;
    private final boolean hard;

    public Violation(String code, String message, boolean hard) {
        this.code = code;
        this.message = message;
        this.hard = hard;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public boolean isHard() {
        return hard;
    }

    /** Violations about the room only (busy or closed); the session could fit with another room. */
    public boolean isRoomRelated() {
        return code.equals("HC-02") || code.equals("HC-09");
    }

    @Override
    public String toString() {
        return code + " " + message;
    }
}
