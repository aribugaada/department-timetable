# Department Course Timetable Management System

SENG 271 term project. A Java console application that reads course, instructor, room and
special-request data from files and automatically generates a weekly timetable (Mon-Fri,
09:00-17:00, one-hour slots) for the four year groups of a Software Engineering department.
Every assignment satisfies all hard constraints (HC-01 to HC-09); soft constraints (SC-01 to SC-04)
produce warnings. Sessions that cannot be placed are reported with the reason, and a classroom
request email draft can be generated for sessions without a suitable room.

**Team:** Ada Arıbuğa ([aribugaada](https://github.com/aribugaada)) · Selin Karacaferoğlu ([seliinkraca1](https://github.com/seliinkraca1))

## Requirements

- Java JDK 17 or newer (no external libraries)

## How to compile and run

Run the commands from the project folder (the folder that contains `src/` and `data/`).

```
javac -d out src/*.java
java -cp out Main
```

Optional: give another data folder as an argument, e.g. `java -cp out Main data`.

In IntelliJ IDEA: open the project folder, mark `src` as Sources Root, set the working directory
of the run configuration to the project folder, and run `Main`.

Typical use: **1** (load data) → **2** (generate) → **3 / 4 / 5** (view) → **6** (modify) →
**7** (classroom request) → **8** (save).

## Project structure

```
department-timetable/
├── data/          input files (sample data set)
├── docs/          SRS, SDD, checkpoint reports and test results (PDF)
├── output/        generated timetables and email drafts
└── src/           Java source code
```

| Class | Responsibility |
| --- | --- |
| `Main` | Console menu (Screen 1) and one method per menu option |
| `DataLoader` | Reads and validates the four input files; skips faulty records with a warning |
| `DataStore` | Holds all instructors, rooms, courses and requests; lookup by id |
| `Course` | A course; creates its theory session and/or laboratory session |
| `Session` | One teaching block (e.g. `SENG201-T`, `SENG201-L`) with its fixed-time / room requests |
| `Instructor` | Unavailable times (HC-07) and preferred times (SC-02) |
| `Room` | Type, capacity and unavailable times (HC-05, HC-06, HC-09) |
| `TimeSlot` | A block of consecutive hours on one day, e.g. `Wed 13:00-16:00` |
| `Assignment` | A placed session: session + time slot + room |
| `Timetable` | All assignments, unscheduled sessions with reasons, soft warnings |
| `ConstraintChecker` | All hard and soft rules; used by the algorithm and by manual changes |
| `Scheduler` | The automatic timetable generation algorithm |
| `TimetablePrinter` | Year-group grids, session lists, reports, saving to TXT / CSV |
| `EmailGenerator` | Classroom request email draft and suggested time |
| `SpecialRequest`, `Violation`, `UnscheduledSession` | Requests, broken rules and failed sessions |
| `Day`, `RoomType`, `SessionType` | Enumerations |

## Scheduling algorithm

1. Load and validate all files.
2. Split each course into a theory block and a laboratory block.
3. Place sessions with a fixed-time request first, only at that time. If a mandatory fixed time
   breaks a hard constraint, the session stays unscheduled and the violated rule is reported.
4. Sort the remaining sessions by year group, course code, theory before lab.
5. For each session try every day (Mon → Fri) and start hour (09:00 →), and for each time every
   suitable room from the smallest to the largest. A combination is valid only if all hard
   constraints pass. The first valid combination without soft warnings is taken; otherwise the
   first valid combination is taken and its warnings are recorded.
6. If no combination is valid the session stays unscheduled, as **NO ROOM** (no room of the right
   type and size, or every suitable room busy) or **CONSTRAINT** (instructor, year group or fixed
   time). Only NO ROOM sessions lead to a classroom request.

**Limitation:** placed sessions are never moved again (no backtracking), so a session may stay
unscheduled even if a valid timetable exists with a different processing order.

## Input file formats

Lines starting with `#` and empty lines are ignored. Times are written as `Day HH-HH`
(e.g. `Wed 13-16`) or just `Day` for the whole day.

**data/courses.csv** (CSV with header)
`code,title,year,instructorId,theoryHours,labHours,students,theoryRoomType`

```
SENG201,Object-Oriented Programming,2,I02,3,2,55,Classroom
```

Year is 1-4; hours are whole numbers 0-8; the instructor must exist in instructors.txt;
`theoryRoomType` is optional (default Classroom). Laboratory blocks always need a Laboratory.
Titles must not contain commas.

**data/instructors.txt** (TXT, `;`-separated)
`ID; Name; unavailable=...; available=...; prefers=morning|afternoon`

```
I02; Dr. Demir; available=Mon, Tue, Wed, Thu
I03; Dr. Yildiz; unavailable=Mon 09-12
I05; Dr. Aksoy; prefers=morning
```

**data/rooms.csv** (CSV with header)
`id,type,capacity,unavailable` (unavailable times separated by `|`, may be empty)

```
A102,Classroom,40,Thu 13-17
```

**data/constraints.txt** (TXT, `;`-separated)
`PRIORITY; TARGET; TYPE; VALUE`. PRIORITY is MANDATORY or PREFERRED; TARGET is a course code or a
session id such as `SENG401-L`; TYPE is FIXED_TIME, ROOM, INSTRUCTOR_UNAVAILABLE or
LAB_BEFORE_THEORY.

```
MANDATORY; SENG301; FIXED_TIME; Wed 13-16
MANDATORY; SENG401-L; ROOM; B202
MANDATORY; SENG201; INSTRUCTOR_UNAVAILABLE; Fri
PREFERRED; SENG203; LAB_BEFORE_THEORY; -
```

The sample data contains one faulty course line and one request for a course that does not
exist, to show the input error handling.

## Outputs

- `output/timetable.txt`: weekly grid of every year group, unscheduled sessions and warnings
- `output/timetable.csv`: one line per scheduled session
- `output/classroom_request_<SESSION>.txt`: classroom request email draft
Reviewed by Selin Karacaferoğlu.