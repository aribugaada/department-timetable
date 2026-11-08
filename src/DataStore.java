import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds all objects created from the input files. Maps keep the file order and give lookup by id.
 */
public class DataStore {
    private final Map<String, Instructor> instructors = new LinkedHashMap<>();
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<String, Course> courses = new LinkedHashMap<>();
    private final List<SpecialRequest> requests = new ArrayList<>();

    public Map<String, Instructor> getInstructors() {
        return instructors;
    }

    public Map<String, Room> getRooms() {
        return rooms;
    }

    public Map<String, Course> getCourses() {
        return courses;
    }

    public List<SpecialRequest> getRequests() {
        return requests;
    }

    public Instructor findInstructor(String id) {
        return instructors.get(id.trim().toUpperCase());
    }

    public Room findRoom(String id) {
        return rooms.get(id.trim().toUpperCase());
    }

    public Course findCourse(String code) {
        return courses.get(code.trim().toUpperCase());
    }

    /** Finds a session by id such as "SENG201-L" (case-insensitive). */
    public Session findSession(String id) {
        if (id == null) {
            return null;
        }
        String t = id.trim().toUpperCase();
        int dash = t.lastIndexOf('-');
        if (dash < 0) {
            return null;
        }
        Course c = courses.get(t.substring(0, dash));
        if (c == null) {
            return null;
        }
        String suffix = t.substring(dash + 1);
        for (Session s : c.getSessions()) {
            if (s.getType().getSuffix().equals(suffix)) {
                return s;
            }
        }
        return null;
    }

    /** All sessions of all courses, in file order (theory before lab). */
    public List<Session> getAllSessions() {
        List<Session> list = new ArrayList<>();
        for (Course c : courses.values()) {
            list.addAll(c.getSessions());
        }
        return list;
    }

    public boolean isEmpty() {
        return courses.isEmpty() || rooms.isEmpty();
    }

    public void clear() {
        instructors.clear();
        rooms.clear();
        courses.clear();
        requests.clear();
    }
}
