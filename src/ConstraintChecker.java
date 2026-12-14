/**
 * Checks every hard constraint for one candidate placement of a complete block.
 * The same method will be reused for manual modifications (Code v5).
 *
 * Order of checks: cheap, room-only rules first (HC-04, HC-06, HC-05, request, HC-09),
 * then the instructor's availability (HC-07), then overlaps with existing assignments
 * (HC-02 room, HC-01 instructor, HC-03 year group). The first failed rule is returned.
 */
public class ConstraintChecker {

    /** Returns null if the candidate satisfies all hard constraints, otherwise the first violation. */
    public Violation check(Session s, int day, int start, Room room, Timetable timetable) {
        int hours = s.getHours();
        String block = TimeSlot.rangeText(day, start, hours);

        // HC-04 Working hours: the whole block must lie between 09:00 and 17:00, Mon-Fri.
        if (day < 0 || day >= TimeSlot.DAYS.length || start < TimeSlot.FIRST_HOUR
                || start + hours > TimeSlot.LAST_HOUR) {
            return new Violation("HC-04", "block " + s.getId() + " (" + hours + " h) starting "
                    + TimeSlot.hourText(start) + " does not finish by 17:00");
        }
        // HC-06 Room type.
        if (room.getType() != s.getRequiredRoomType()) {
            return new Violation("HC-06", room.getId() + " is a " + room.getType().getLabel()
                    + "; " + s.getId() + " needs a " + s.getRequiredRoomType().getLabel());
        }
        // HC-05 Room capacity.
        if (room.getCapacity() < s.getStudents()) {
            return new Violation("HC-05", room.getId() + " has " + room.getCapacity()
                    + " seats; " + s.getId() + " has " + s.getStudents() + " students");
        }
        // HC-08 Fixed-time requirement.
        if (s.hasFixedTime() && (s.getFixedStart().getDay() != day || s.getFixedStart().getStartHour() != start)) {
            return new Violation("HC-08", s.getId() + " is fixed at " + s.getFixedStart());
        }
        // Mandatory room request (special request).
        if (s.getRequiredRoom() != null && s.getRequiredRoom() != room) {
            return new Violation("REQ", s.getId() + " must use " + s.getRequiredRoom().getId());
        }
        // HC-09 Room availability.
        if (!room.isAvailable(day, start, hours)) {
            return new Violation("HC-09", room.getId() + " is unavailable during " + block);
        }
        // HC-07 Instructor availability, checked for every hour of the block.
        Instructor instructor = s.getInstructor();
        if (!instructor.isAvailable(day, start, hours)) {
            return new Violation("HC-07", "instructor " + instructor.getName() + " is unavailable during "
                    + block + " (unavailable: " + instructor.getAvailability() + ")");
        }
        // HC-02 Room conflict.
        Assignment clash = timetable.findRoomClash(room, day, start, hours);
        if (clash != null) {
            return new Violation("HC-02", room.getId() + " is used by " + clash.getSession().getId() + " ("
                    + TimeSlot.rangeText(clash.getDay(), clash.getStartHour(), clash.getSession().getHours()) + ")");
        }
        // HC-01 Instructor conflict.
        clash = timetable.findInstructorClash(instructor, day, start, hours);
        if (clash != null) {
            return new Violation("HC-01", instructor.getName() + " already teaches " + clash.getSession().getId() + " ("
                    + TimeSlot.rangeText(clash.getDay(), clash.getStartHour(), clash.getSession().getHours()) + ")");
        }
        // HC-03 Year-group conflict.
        clash = timetable.findYearClash(s.getYear(), day, start, hours);
        if (clash != null) {
            return new Violation("HC-03", "Year " + s.getYear() + " already has " + clash.getSession().getId() + " ("
                    + TimeSlot.rangeText(clash.getDay(), clash.getStartHour(), clash.getSession().getHours()) + ")");
        }
        return null;
    }
}
