/** A session the scheduler could not place, with the problem type and the reason. */
public class UnassignedSession {
    /** NO_ROOM can be solved with a classroom request; CONSTRAINT needs the coordinator. */
    public enum ProblemType { NO_ROOM, CONSTRAINT }

    private final Session session;
    private final ProblemType problemType;
    private final String reason;

    public UnassignedSession(Session session, ProblemType problemType, String reason) {
        this.session = session;
        this.problemType = problemType;
        this.reason = reason;
    }

    public Session getSession() { return session; }
    public ProblemType getProblemType() { return problemType; }
    public String getReason() { return reason; }

    public String problemLabel() {
        return problemType == ProblemType.NO_ROOM ? "NO ROOM" : "CONSTRAINT";
    }
}
