import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything read from the input folder: objects keyed by ID, in file order, plus warnings. */
public class DataSet {
    private final String folder;
    private final Map<String, Instructor> instructors = new LinkedHashMap<>();
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<String, Course> courses = new LinkedHashMap<>();
    private final List<SpecialRequest> requests = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private final List<String> summary = new ArrayList<>();

    public DataSet(String folder) { this.folder = folder; }

    public String getFolder() { return folder; }
    public Map<String, Instructor> getInstructors() { return instructors; }
    public Map<String, Room> getRooms() { return rooms; }
    public Map<String, Course> getCourses() { return courses; }
    public List<SpecialRequest> getRequests() { return requests; }
    public List<String> getWarnings() { return warnings; }
    public List<String> getSummary() { return summary; }

    /** All sessions in course-file order, theory block before laboratory block. */
    public List<Session> getSessions() {
        List<Session> list = new ArrayList<>();
        for (Course c : courses.values()) list.addAll(c.getSessions());
        return list;
    }

    public boolean isEmpty() { return courses.isEmpty() || rooms.isEmpty(); }
}
