/**
 * A session that could not be placed, with the reason (Screen 5).
 * NO_ROOM problems can be solved with a classroom request; CONSTRAINT problems need the coordinator.
 */
public class UnscheduledSession {
    public enum ProblemType { NO_ROOM, CONSTRAINT }

    private final Session session;
    private final ProblemType problemType;
    private final String reason;

    public UnscheduledSession(Session session, ProblemType problemType, String reason) {
        this.session = session;
        this.problemType = problemType;
        this.reason = reason;
    }

    public Session getSession() {
        return session;
    }

    public ProblemType getProblemType() {
        return problemType;
    }

    public String getReason() {
        return reason;
    }

    public String problemLabel() {
        return problemType == ProblemType.NO_ROOM ? "NO ROOM" : "CONSTRAINT";
    }
}
