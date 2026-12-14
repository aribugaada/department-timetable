import java.util.ArrayList;
import java.util.List;

/** An instructor with unavailable periods (HC-07) and optional preferred teaching times (SC-02). */
public class Instructor {
    private final String id;
    private final String name;
    private final WeeklyAvailability availability = new WeeklyAvailability();
    private final WeeklyAvailability preferred = new WeeklyAvailability();
    private final List<Course> courses = new ArrayList<>();

    /** preferredTimes uses the same format as unavailable periods, e.g. "Mon-Fri 09-12". */
    public Instructor(String id, String name, String preferredTimes) {
        this.id = id;
        this.name = name;
        preferred.parse(preferredTimes);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public WeeklyAvailability getAvailability() { return availability; }
    public WeeklyAvailability getPreferred() { return preferred; }
    public String getPreferredTimes() { return preferred.toString(); }
    public List<Course> getCourses() { return courses; }

    public void addCourse(Course course) { courses.add(course); }

    /** HC-07: true when the instructor can teach every hour of the block. */
    public boolean isAvailable(int day, int start, int hours) {
        return availability.isAvailable(day, start, hours);
    }

    public boolean hasPreferences() { return !preferred.isEmpty(); }

    /** SC-02: true when the instructor has no preferences or the whole block lies in preferred times. */
    public boolean prefers(int day, int start, int hours) {
        return !hasPreferences() || preferred.covers(day, start, hours);
    }

    @Override
    public String toString() { return name; }
}
