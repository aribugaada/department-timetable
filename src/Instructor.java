import java.util.ArrayList;
import java.util.List;

/** An instructor with unavailable periods (HC-07) and optional preferred times (SC-02). */
public class Instructor {
    private final String id;
    private final String name;
    private final WeeklyAvailability availability = new WeeklyAvailability();
    private final String preferredTimes;
    private final List<Course> courses = new ArrayList<>();

    public Instructor(String id, String name, String preferredTimes) {
        this.id = id;
        this.name = name;
        this.preferredTimes = preferredTimes == null ? "" : preferredTimes.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPreferredTimes() { return preferredTimes; }
    public WeeklyAvailability getAvailability() { return availability; }
    public List<Course> getCourses() { return courses; }

    public void addCourse(Course course) { courses.add(course); }

    /** HC-07: true when the instructor can teach every hour of the block. */
    public boolean isAvailable(int day, int start, int hours) {
        return availability.isAvailable(day, start, hours);
    }

    @Override
    public String toString() { return name; }
}
