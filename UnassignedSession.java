/** A session that is not in the timetable, with the problem type and the reason. */
public class UnassignedSession {
    /**
     * NO_ROOM can be solved with a classroom request; CONSTRAINT needs the coordinator;
     * REMOVED means the coordinator removed the assignment by hand.
     */
    public enum ProblemType { NO_ROOM, CONSTRAINT, REMOVED }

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
        switch (problemType) {
            case NO_ROOM: return "NO ROOM";
            case REMOVED: return "REMOVED";
            default: return "CONSTRAINT";
        }
    }
}
