import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the four input files (Section 3.7) and fills a DataStore.
 * Two formats are used: CSV (courses, rooms) and semicolon-separated TXT (instructors, constraints).
 * A faulty record is skipped with a warning; the program never stops because of bad input.
 */
public class DataLoader {
    private final DataStore store;
    private final List<String> messages = new ArrayList<>();  // one summary line per file
    private final List<String> warnings = new ArrayList<>();

    public DataLoader(DataStore store) {
        this.store = store;
    }

    public List<String> getMessages() {
        return messages;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    /**
     * Loads all files from the folder. Instructors and rooms are read first because courses and
     * requests refer to them. Returns true if enough data was loaded to generate a timetable.
     */
    public boolean loadAll(String folder) {
        store.clear();
        messages.clear();
        warnings.clear();
        loadInstructors(new File(folder, "instructors.txt"));
        loadRooms(new File(folder, "rooms.csv"));
        loadCourses(new File(folder, "courses.csv"));
        loadConstraints(new File(folder, "constraints.txt"));
        return !store.isEmpty();
    }

    // ------------------------------------------------------------------ files

    /** Reads all lines; returns null (and records an error) if the file cannot be read. */
    private List<String> readLines(File file) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            return lines;
        } catch (IOException e) {
            messages.add(String.format("Reading %-28s ERROR: file not found or not readable", file.getPath()));
            warnings.add(file.getName() + ": file is missing -> no records loaded from it");
            return null;
        }
    }

    /** Blank lines and lines starting with # are comments. */
    private boolean isSkippable(String line) {
        String t = line.trim();
        return t.isEmpty() || t.startsWith("#");
    }

    private void warn(File file, int lineNo, String text) {
        warnings.add(file.getName() + ", line " + lineNo + ": " + text);
    }

    private void summary(File file, int count, String what) {
        messages.add(String.format("Reading %-28s %d %s loaded", file.getPath() + " ....", count, what));
    }

    // ------------------------------------------------------------ instructors

    /**
     * Format: ID; Name; key=value; key=value ...
     *   unavailable=Mon 09-12, Fri      (HC-07)
     *   available=Tue, Wed, Thu         (only these days; the others become unavailable)
     *   prefers=morning | afternoon     (SC-02)
     */
    private void loadInstructors(File file) {
        List<String> lines = readLines(file);
        if (lines == null) {
            return;
        }
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i);
            if (isSkippable(line)) {
                continue;
            }
            String[] f = line.split(";");
            if (f.length < 2 || f[0].trim().isEmpty() || f[1].trim().isEmpty()) {
                warn(file, lineNo, "incomplete record (ID and name are required) -> record skipped");
                continue;
            }
            String id = f[0].trim().toUpperCase();
            if (store.getInstructors().containsKey(id)) {
                warn(file, lineNo, "duplicate instructor id \"" + id + "\" -> record skipped");
                continue;
            }
            Instructor ins = new Instructor(id, f[1].trim());
            boolean ok = true;
            for (int k = 2; k < f.length && ok; k++) {
                ok = applyInstructorField(ins, f[k].trim(), file, lineNo);
            }
            if (ok) {
                store.getInstructors().put(id, ins);
                count++;
            }
        }
        summary(file, count, "instructors");
    }

    private boolean applyInstructorField(Instructor ins, String field, File file, int lineNo) {
        if (field.isEmpty()) {
            return true;
        }
        int eq = field.indexOf('=');
        if (eq < 0) {
            warn(file, lineNo, "field \"" + field + "\" is not key=value -> record skipped");
            return false;
        }
        String key = field.substring(0, eq).trim().toLowerCase();
        String value = field.substring(eq + 1).trim();
        if (value.isEmpty() || value.equals("-")) {
            return true;
        }
        switch (key) {
            case "unavailable":
                for (String part : value.split(",")) {
                    TimeSlot slot = TimeSlot.parse(part);
                    if (slot == null) {
                        warn(file, lineNo, "invalid time \"" + part.trim() + "\" -> record skipped");
                        return false;
                    }
                    ins.addUnavailable(slot);
                }
                return true;
            case "available":
                boolean[] allowed = new boolean[Day.values().length];
                for (String part : value.split(",")) {
                    Day d = Day.parse(part);
                    if (d == null) {
                        warn(file, lineNo, "invalid day \"" + part.trim() + "\" -> record skipped");
                        return false;
                    }
                    allowed[d.ordinal()] = true;
                }
                for (Day d : Day.values()) {
                    if (!allowed[d.ordinal()]) {
                        ins.addUnavailable(new TimeSlot(d, TimeSlot.FIRST_HOUR, TimeSlot.SLOTS_PER_DAY));
                    }
                }
                return true;
            case "prefers":
                if (value.equalsIgnoreCase("morning")) {
                    ins.setPreference(Instructor.Preference.MORNING);
                } else if (value.equalsIgnoreCase("afternoon")) {
                    ins.setPreference(Instructor.Preference.AFTERNOON);
                } else {
                    warn(file, lineNo, "unknown preference \"" + value + "\" -> preference ignored");
                }
                return true;
            default:
                warn(file, lineNo, "unknown field \"" + key + "\" -> field ignored");
                return true;
        }
    }

    // ------------------------------------------------------------------ rooms

    /** Format (CSV, header line): id,type,capacity,unavailable   e.g. B201,Laboratory,30,Fri 13-17|Mon */
    private void loadRooms(File file) {
        List<String> lines = readLines(file);
        if (lines == null) {
            return;
        }
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i);
            if (isSkippable(line) || (i == 0 && line.toLowerCase().startsWith("id,"))) {
                continue;
            }
            String[] f = line.split(",", -1);
            if (f.length < 3 || f[0].trim().isEmpty()) {
                warn(file, lineNo, "incomplete record (id, type, capacity required) -> record skipped");
                continue;
            }
            String id = f[0].trim().toUpperCase();
            RoomType type = RoomType.parse(f[1]);
            if (type == null) {
                warn(file, lineNo, "invalid room type \"" + f[1].trim() + "\" -> record skipped");
                continue;
            }
            Integer cap = parsePositiveInt(f[2]);
            if (cap == null) {
                warn(file, lineNo, "invalid value \"" + f[2].trim() + "\" for capacity -> record skipped");
                continue;
            }
            if (store.getRooms().containsKey(id)) {
                warn(file, lineNo, "duplicate room id \"" + id + "\" -> record skipped");
                continue;
            }
            Room room = new Room(id, type, cap);
            boolean ok = true;
            if (f.length > 3 && !f[3].trim().isEmpty() && !f[3].trim().equals("-")) {
                for (String part : f[3].split("\\|")) {
                    TimeSlot slot = TimeSlot.parse(part);
                    if (slot == null) {
                        warn(file, lineNo, "invalid time \"" + part.trim() + "\" -> record skipped");
                        ok = false;
                        break;
                    }
                    room.addUnavailable(slot);
                }
            }
            if (ok) {
                store.getRooms().put(id, room);
                count++;
            }
        }
        summary(file, count, "rooms");
    }

    // ---------------------------------------------------------------- courses

    /**
     * Format (CSV, header line):
     * code,title,year,instructorId,theoryHours,labHours,students,theoryRoomType
     * theoryRoomType is optional (default Classroom). Lab blocks always need a Laboratory.
     */
    private void loadCourses(File file) {
        List<String> lines = readLines(file);
        if (lines == null) {
            return;
        }
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i);
            if (isSkippable(line) || (i == 0 && line.toLowerCase().startsWith("code,"))) {
                continue;
            }
            String[] f = line.split(",", -1);
            if (f.length < 7) {
                warn(file, lineNo, "incomplete record (" + f.length + " of 7 fields) -> record skipped");
                continue;
            }
            String code = f[0].trim().toUpperCase();
            String title = f[1].trim();
            if (code.isEmpty() || title.isEmpty()) {
                warn(file, lineNo, "course code or title is empty -> record skipped");
                continue;
            }
            Integer year = parseInt(f[2]);
            if (year == null || year < 1 || year > 4) {
                warn(file, lineNo, "invalid value \"" + f[2].trim() + "\" for year (1-4) -> record skipped");
                continue;
            }
            Instructor ins = store.findInstructor(f[3]);
            if (ins == null) {
                warn(file, lineNo, "instructor \"" + f[3].trim() + "\" not found -> record skipped");
                continue;
            }
            Integer theory = parseInt(f[4]);
            if (theory == null || theory < 0 || theory > TimeSlot.SLOTS_PER_DAY) {
                warn(file, lineNo, "invalid value \"" + f[4].trim() + "\" for theory hours -> record skipped");
                continue;
            }
            Integer lab = parseInt(f[5]);
            if (lab == null || lab < 0 || lab > TimeSlot.SLOTS_PER_DAY) {
                warn(file, lineNo, "invalid value \"" + f[5].trim() + "\" for lab hours -> record skipped");
                continue;
            }
            if (theory + lab == 0) {
                warn(file, lineNo, "course has no theory or lab hours -> record skipped");
                continue;
            }
            Integer students = parsePositiveInt(f[6]);
            if (students == null) {
                warn(file, lineNo, "invalid value \"" + f[6].trim() + "\" for students -> record skipped");
                continue;
            }
            RoomType theoryType = RoomType.CLASSROOM;
            if (f.length > 7 && !f[7].trim().isEmpty()) {
                theoryType = RoomType.parse(f[7]);
                if (theoryType == null) {
                    warn(file, lineNo, "invalid room type \"" + f[7].trim() + "\" -> record skipped");
                    continue;
                }
            }
            if (store.getCourses().containsKey(code)) {
                warn(file, lineNo, "duplicate course code \"" + code + "\" -> record skipped");
                continue;
            }
            Course course = new Course(code, title, year, ins, theory, lab, students, theoryType);
            ins.addCourse(course);
            store.getCourses().put(code, course);
            count++;
        }
        summary(file, count, "courses");
    }

    // ------------------------------------------------------------ constraints

    /**
     * Format: PRIORITY; TARGET; TYPE; VALUE
     *   MANDATORY; SENG301-T; FIXED_TIME; Wed 13-16
     *   PREFERRED; SENG401-L; ROOM; B202
     *   MANDATORY; SENG201; INSTRUCTOR_UNAVAILABLE; Fri
     *   PREFERRED; SENG401; LAB_BEFORE_THEORY; -
     * TARGET is a course code or a session id. A course code means the theory block for FIXED_TIME
     * (the lab block if there is no theory), and the block of matching room type for ROOM.
     */
    private void loadConstraints(File file) {
        List<String> lines = readLines(file);
        if (lines == null) {
            return;
        }
        int count = 0;
        int mandatory = 0;
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i);
            if (isSkippable(line)) {
                continue;
            }
            String[] f = line.split(";");
            if (f.length < 3) {
                warn(file, lineNo, "incomplete record (PRIORITY; TARGET; TYPE; VALUE) -> request ignored");
                continue;
            }
            String prio = f[0].trim().toUpperCase();
            if (!prio.equals("MANDATORY") && !prio.equals("PREFERRED")) {
                warn(file, lineNo, "priority must be MANDATORY or PREFERRED -> request ignored");
                continue;
            }
            boolean isMandatory = prio.equals("MANDATORY");
            String target = f[1].trim().toUpperCase();
            SpecialRequest.Type type;
            try {
                type = SpecialRequest.Type.valueOf(f[2].trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                warn(file, lineNo, "unknown request type \"" + f[2].trim() + "\" -> request ignored");
                continue;
            }
            String value = f.length > 3 ? f[3].trim() : "-";
            SpecialRequest req = new SpecialRequest(type, isMandatory, target, value, lineNo);
            String error = applyRequest(req);
            if (error != null) {
                warn(file, lineNo, error + " -> request ignored");
                continue;
            }
            store.getRequests().add(req);
            count++;
            if (isMandatory) {
                mandatory++;
            }
        }
        messages.add(String.format("Reading %-28s %d requests loaded (%d mandatory, %d preferred)",
                file.getPath() + " ....", count, mandatory, count - mandatory));
    }

    /** Applies a request to the model objects. Returns an error text, or null on success. */
    private String applyRequest(SpecialRequest req) {
        String target = req.getTarget();
        boolean hasSuffix = target.endsWith("-T") || target.endsWith("-L");
        String courseCode = hasSuffix ? target.substring(0, target.length() - 2) : target;
        Course course = store.findCourse(courseCode);
        if (course == null) {
            return "course \"" + courseCode + "\" not found";
        }
        Session session = hasSuffix ? store.findSession(target) : null;
        if (hasSuffix && session == null) {
            return "session \"" + target + "\" does not exist";
        }
        switch (req.getType()) {
            case FIXED_TIME: {
                if (session == null) {
                    session = course.getSession(SessionType.THEORY);
                    if (session == null) {
                        session = course.getSession(SessionType.LAB);
                    }
                }
                TimeSlot slot = TimeSlot.parse(req.getValue());
                if (slot == null) {
                    return "invalid time \"" + req.getValue() + "\"";
                }
                if (slot.getLength() != session.getHours()) {
                    return "time " + slot + " is " + slot.getLength() + " h but " + session.getId()
                            + " needs " + session.getHours() + " h";
                }
                session.setFixedSlot(slot, req.isMandatory());
                return null;
            }
            case ROOM: {
                Room room = store.findRoom(req.getValue());
                if (room == null) {
                    return "room \"" + req.getValue() + "\" not found";
                }
                if (session != null) {
                    session.setRequiredRoom(room, req.isMandatory());
                } else {
                    boolean any = false;
                    for (Session s : course.getSessions()) {
                        if (s.getRequiredRoomType() == room.getType()) {
                            s.setRequiredRoom(room, req.isMandatory());
                            any = true;
                        }
                    }
                    if (!any) {
                        return "course " + courseCode + " has no block that needs a " + room.getType().getLabel();
                    }
                }
                return null;
            }
            case INSTRUCTOR_UNAVAILABLE: {
                TimeSlot slot = TimeSlot.parse(req.getValue());
                if (slot == null) {
                    return "invalid time \"" + req.getValue() + "\"";
                }
                if (req.isMandatory()) {
                    course.getInstructor().addUnavailable(slot);
                } else {
                    course.getInstructor().addAvoid(slot);
                }
                return null;
            }
            case LAB_BEFORE_THEORY:
                course.setLabMayPrecedeTheory(true);
                return null;
            default:
                return "unsupported request";
        }
    }

    // ---------------------------------------------------------------- numbers

    private Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parsePositiveInt(String text) {
        Integer v = parseInt(text);
        return (v == null || v <= 0) ? null : v;
    }
}
