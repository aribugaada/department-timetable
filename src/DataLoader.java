import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the four input files and builds Instructor, Room, Course/Session and SpecialRequest objects.
 *   instructors.txt  semicolon-separated text: id;name;unavailable;preferred (e.g. Mon-Fri 09-12)
 *   rooms.csv        CSV: id,type,capacity,unavailable
 *   courses.csv      CSV: code,title,year,instructorId,theoryHours,labHours,students
 *   constraints.txt  semicolon-separated text: course;session;requestType;value;priority
 *                    requestType: FIXED_TIME, REQUIRED_ROOM or LAB_BEFORE_THEORY
 * A faulty record is skipped with a warning (file, line, problem); the program never stops on bad input.
 * Instructors and rooms are read before courses and requests because those refer to them.
 */
public class DataLoader {

    public DataSet loadAll(String folder) {
        DataSet data = new DataSet(folder);
        loadInstructors(data, Paths.get(folder, "instructors.txt"));
        loadRooms(data, Paths.get(folder, "rooms.csv"));
        loadCourses(data, Paths.get(folder, "courses.csv"));
        loadConstraints(data, Paths.get(folder, "constraints.txt"));
        return data;
    }

    /** Reads non-empty, non-comment lines; each entry is {lineNumber, text}. Returns null if missing. */
    private List<String[]> readLines(DataSet data, Path path) {
        if (!Files.exists(path)) {
            data.getWarnings().add(path.getFileName() + ": file not found at " + path + " -> nothing loaded");
            return null;
        }
        List<String[]> lines = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new FileReader(path.toFile()))) {
            String line;
            int number = 0;
            while ((line = in.readLine()) != null) {
                number++;
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                lines.add(new String[]{String.valueOf(number), t});
            }
        } catch (IOException e) {
            data.getWarnings().add(path.getFileName() + ": could not be read (" + e.getMessage() + ")");
            return null;
        }
        return lines;
    }

    private void warn(DataSet data, Path path, String line, String problem) {
        data.getWarnings().add(path.getFileName() + ", line " + line + ": " + problem);
    }

    private static int parseInt(String value, String field) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid value \"" + value.trim() + "\" for " + field);
        }
    }

    // ---------------------------------------------------------------- instructors.txt
    private void loadInstructors(DataSet data, Path path) {
        List<String[]> lines = readLines(data, path);
        if (lines == null) return;
        int skipped = 0;
        for (String[] entry : lines) {
            String[] f = entry[1].split(";", -1);
            try {
                if (f.length < 2 || f[0].isBlank() || f[1].isBlank()) {
                    throw new IllegalArgumentException("incomplete record (id and name are required)");
                }
                String id = f[0].trim();
                if (data.getInstructors().containsKey(id)) throw new IllegalArgumentException("duplicate instructor " + id);
                Instructor ins = new Instructor(id, f[1].trim(), f.length > 3 ? f[3] : "");
                if (f.length > 2) ins.getAvailability().parse(f[2]);
                data.getInstructors().put(id, ins);
            } catch (IllegalArgumentException e) {
                warn(data, path, entry[0], e.getMessage() + " -> record skipped");
                skipped++;
            }
        }
        data.getSummary().add(String.format("Reading %-28s %d instructors loaded, %d skipped",
                path + " ", data.getInstructors().size(), skipped));
    }

    // ---------------------------------------------------------------- rooms.csv
    private void loadRooms(DataSet data, Path path) {
        List<String[]> lines = readLines(data, path);
        if (lines == null) return;
        int skipped = 0;
        for (String[] entry : lines) {
            String[] f = entry[1].split(",", -1);
            try {
                if (f.length < 3) throw new IllegalArgumentException("incomplete record (id, type and capacity are required)");
                String id = f[0].trim();
                RoomType type = RoomType.parse(f[1]);
                if (type == null) throw new IllegalArgumentException("unknown room type \"" + f[1].trim() + "\"");
                int capacity = parseInt(f[2], "capacity");
                if (capacity <= 0) throw new IllegalArgumentException("capacity must be greater than 0");
                if (data.getRooms().containsKey(id)) throw new IllegalArgumentException("duplicate room " + id);
                Room room = new Room(id, type, capacity);
                if (f.length > 3) room.getAvailability().parse(f[3]);
                data.getRooms().put(id, room);
            } catch (IllegalArgumentException e) {
                warn(data, path, entry[0], e.getMessage() + " -> record skipped");
                skipped++;
            }
        }
        data.getSummary().add(String.format("Reading %-28s %d rooms loaded, %d skipped",
                path + " ", data.getRooms().size(), skipped));
    }

    // ---------------------------------------------------------------- courses.csv
    private void loadCourses(DataSet data, Path path) {
        List<String[]> lines = readLines(data, path);
        if (lines == null) return;
        int skipped = 0;
        for (String[] entry : lines) {
            String[] f = entry[1].split(",", -1);
            try {
                if (f.length < 7) throw new IllegalArgumentException("incomplete record (7 fields expected, found " + f.length + ")");
                String code = f[0].trim();
                if (code.isEmpty()) throw new IllegalArgumentException("course code is empty");
                if (data.getCourses().containsKey(code)) throw new IllegalArgumentException("duplicate course " + code);
                int year = parseInt(f[2], "year");
                if (year < 1 || year > 4) throw new IllegalArgumentException("year must be 1-4, found " + year);
                int theory = parseInt(f[4], "theory hours");
                int lab = parseInt(f[5], "lab hours");
                int students = parseInt(f[6], "students");
                if (theory < 0 || lab < 0) throw new IllegalArgumentException("hours cannot be negative");
                if (theory + lab == 0) throw new IllegalArgumentException("course has no theory or lab hours");
                if (students <= 0) throw new IllegalArgumentException("students must be greater than 0");
                Instructor ins = data.getInstructors().get(f[3].trim());
                if (ins == null) throw new IllegalArgumentException("instructor \"" + f[3].trim() + "\" not found");
                Course course = new Course(code, f[1].trim(), year, ins, theory, lab, students);
                ins.addCourse(course);
                data.getCourses().put(code, course);
            } catch (IllegalArgumentException e) {
                warn(data, path, entry[0], e.getMessage() + " -> record skipped");
                skipped++;
            }
        }
        data.getSummary().add(String.format("Reading %-28s %d courses loaded (%d sessions), %d skipped",
                path + " ", data.getCourses().size(), data.getSessions().size(), skipped));
    }

    // ---------------------------------------------------------------- constraints.txt
    private void loadConstraints(DataSet data, Path path) {
        List<String[]> lines = readLines(data, path);
        if (lines == null) return;
        int skipped = 0;
        int mandatory = 0;
        for (String[] entry : lines) {
            String[] f = entry[1].split(";", -1);
            try {
                if (f.length < 5) throw new IllegalArgumentException("incomplete record (5 fields expected)");
                Course course = data.getCourses().get(f[0].trim());
                if (course == null) throw new IllegalArgumentException("course \"" + f[0].trim() + "\" not found");
                SessionType type = SessionType.parse(f[1]);
                if (type == null) throw new IllegalArgumentException("session must be T or L");
                Session session = course.getSession(type);
                if (session == null) throw new IllegalArgumentException(course.getCode() + " has no " + type + " session");
                String priority = f[4].trim().toUpperCase();
                if (!priority.equals("MANDATORY") && !priority.equals("PREFERRED")) {
                    throw new IllegalArgumentException("priority must be MANDATORY or PREFERRED");
                }
                boolean isMandatory = priority.equals("MANDATORY");
                String kindText = f[2].trim().toUpperCase();
                String value = f[3].trim();
                SpecialRequest.Kind kind;
                if (kindText.equals("FIXED_TIME")) {
                    kind = SpecialRequest.Kind.FIXED_TIME;
                    TimeSlot slot = TimeSlot.parse(value);
                    if (slot.getStartHour() + session.getHours() > TimeSlot.LAST_HOUR) {
                        throw new IllegalArgumentException(session.getId() + " (" + session.getHours()
                                + " h) cannot start at " + slot + " and finish by 17:00");
                    }
                    if (isMandatory) session.setFixedStart(slot);
                    else session.setPreferredStart(slot);
                } else if (kindText.equals("REQUIRED_ROOM")) {
                    kind = SpecialRequest.Kind.REQUIRED_ROOM;
                    Room room = data.getRooms().get(value);
                    if (room == null) throw new IllegalArgumentException("room \"" + value + "\" not found");
                    if (isMandatory) session.setRequiredRoom(room);
                    else session.setPreferredRoom(room);
                } else if (kindText.equals("LAB_BEFORE_THEORY")) {
                    kind = SpecialRequest.Kind.LAB_BEFORE_THEORY;
                    if (course.getSession(SessionType.LAB) == null || course.getSession(SessionType.THEORY) == null) {
                        throw new IllegalArgumentException(course.getCode() + " needs both theory and lab for LAB_BEFORE_THEORY");
                    }
                    course.getSession(SessionType.LAB).setLabMayPrecedeTheory(true);
                } else {
                    throw new IllegalArgumentException("unknown request type \"" + f[2].trim() + "\"");
                }
                data.getRequests().add(new SpecialRequest(session, kind, value, isMandatory));
                if (isMandatory) mandatory++;
            } catch (IllegalArgumentException e) {
                warn(data, path, entry[0], e.getMessage() + " -> request ignored");
                skipped++;
            }
        }
        data.getSummary().add(String.format("Reading %-28s %d requests loaded (%d mandatory, %d preferred), %d ignored",
                path + " ", data.getRequests().size(), mandatory, data.getRequests().size() - mandatory, skipped));
    }
}
