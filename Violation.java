/** A hard-constraint violation found for one candidate (session, day, start, room). */
public class Violation {
    private final String rule;      // e.g. "HC-02"
    private final String message;

    public Violation(String rule, String message) {
        this.rule = rule;
        this.message = message;
    }

    public String getRule() { return rule; }
    public String getMessage() { return message; }

    @Override
    public String toString() { return rule + " " + message; }
}
