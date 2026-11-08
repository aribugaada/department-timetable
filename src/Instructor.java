import java.util.ArrayList;
import java.util.List;

/**
 * An instructor with unavailable times (HC-07) and an optional preferred teaching time (SC-02).
 */
public class Instructor {
    /** Preferred teaching time (SC-02). */
    public enum Preference { NONE, MORNING, AFTERNOON }

    private final String id;
    private final String name;
    private final List<TimeSlot> unavailableSlots = new ArrayList<>();
    private final List<TimeSlot> avoidSlots = new ArrayList<>();      // "preferred" unavailability (soft)
    private final List<Course> assignedCourses = new ArrayList<>();
    private Preference preference = Preference.NONE;

    public Instructor(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<TimeSlot> getUnavailableSlots() {
        return unavailableSlots;
    }

    public List<Course> getAssignedCourses() {
        return assignedCourses;
    }

    public Preference getPreference() {
        return preference;
    }

    public void setPreference(Preference preference) {
        this.preference = preference;
    }

    public void addUnavailable(TimeSlot slot) {
        unavailableSlots.add(slot);
    }

    public void addAvoid(TimeSlot slot) {
        avoidSlots.add(slot);
    }

    public void addCourse(Course course) {
        assignedCourses.add(course);
    }

    /** HC-07: returns the unavailable period that overlaps the block, or null if the instructor is free. */
    public TimeSlot findUnavailableOverlap(TimeSlot slot) {
        for (TimeSlot u : unavailableSlots) {
            if (u.overlaps(slot)) {
                return u;
            }
        }
        return null;
    }

    /** SC-02: true if the block fits the instructor's preferred time. */
    public boolean prefers(TimeSlot slot) {
        for (TimeSlot a : avoidSlots) {
            if (a.overlaps(slot)) {
                return false;
            }
        }
        switch (preference) {
            case MORNING:
                return slot.getEndHour() <= 13;
            case AFTERNOON:
                return slot.getStartHour() >= 13;
            default:
                return true;
        }
    }

    public String preferenceText() {
        return preference == Preference.MORNING ? "morning hours"
                : preference == Preference.AFTERNOON ? "afternoon hours" : "other times";
    }

    @Override
    public String toString() {
        return name;
    }
}
