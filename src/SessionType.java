/**
 * A course is split into a theory block (-T) and a laboratory block (-L).
 */
public enum SessionType {
    THEORY("T"), LAB("L");

    private final String suffix;

    SessionType(String suffix) {
        this.suffix = suffix;
    }

    public String getSuffix() {
        return suffix;
    }
}
