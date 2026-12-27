# Department Course Timetable Management System — SENG 271

| Member | GitHub |
|---|---|
| Selin Karacaferoğlu | seliinkraca1 |
| Ada Arıbuğa | aribugaada |

A console application that reads course, instructor, room and special-request files, generates a weekly
timetable that satisfies every hard constraint, warns about broken preferences, lets the coordinator
change the timetable by hand and drafts classroom request emails.

## Requirements
JDK 21 or 25. No external libraries.

## Build and run (from the repository root)

```
javac -d out src/*.java
java -cp out Main                 # sample data in data/
java -cp out Main data/checks     # any other data folder
```

## Menu
| Option | What it does |
|---|---|
| 1 | Load the four input files and show counts and warnings |
| 2 | Generate the timetable: fixed-time requests first, then the other sessions; `[WARN]` lines for soft constraints |
| 3 | Weekly grid of one year group (enter 1–4) |
| 4 | All scheduled sessions |
| 5 | Unscheduled sessions (NO ROOM, CONSTRAINT, REMOVED) and soft-constraint warnings |
| 6 | Move, remove or place a session by hand; hard constraints reject, soft constraints warn |
| 7 | Classroom request email for a NO ROOM session, saved to `output/classroom_request_<course>.txt` |
| 8 | Save `output/timetable.txt` and `output/timetable.csv` |
| 9 | Decision trace of one session: every rejected or skipped candidate and the rule behind it |

## Constraints
- Hard (never broken): HC-01 instructor, HC-02 room, HC-03 year group, HC-04 working hours, HC-05 capacity,
  HC-06 room type, HC-07 instructor availability, HC-08 fixed time, HC-09 room availability, mandatory required room.
- Soft (warning only): SC-01 theory before laboratory, SC-02 instructor preferred times, SC-03 no gaps,
  preferred time or room requests. SC-04 always holds because every block is placed in one piece.

## Input formats
| File | Format | Fields |
|---|---|---|
| `courses.csv` | CSV | code,title,year,instructorId,theoryHours,labHours,students |
| `rooms.csv` | CSV | id,type,capacity,unavailable periods (`Day HH-HH` separated by `\|`) |
| `instructors.txt` | Text, `;`-separated | id;name;unavailable periods;preferred times (e.g. `Mon-Fri 09-12`) |
| `constraints.txt` | Text, `;`-separated | course;T or L;FIXED_TIME, REQUIRED_ROOM or LAB_BEFORE_THEORY;value;MANDATORY or PREFERRED |

Lines starting with `#` are comments. Faulty records are skipped with a warning that names the file and line.

## Algorithm limits
The search is first-fit without backtracking: sessions are placed one by one in file order and never moved
later. A session can therefore stay unscheduled even when another arrangement of the earlier sessions would
have made room for it.

## Tests
The 14 manual test scenarios, their data and inputs are described in `tests/README.md`; outputs are in `output/tests/`.

## Final submission
| Item | File |
|---|---|
| Demonstration video (4:52) | [docs/video/demo-video.mp4](docs/video/demo-video.mp4) (if it does not play in the browser, use the download button) |
| Software Requirements Specification | [docs/requirements/SRS-final.pdf](docs/requirements/SRS-final.pdf) |
| Software Design Document | [docs/design/SDD-final.pdf](docs/design/SDD-final.pdf) |
| UML class diagram | [docs/design/class-diagram-final.png](docs/design/class-diagram-final.png) |
| Algorithm flowchart | [docs/design/flowchart-final.png](docs/design/flowchart-final.png) |
| Test results | [docs/testing/Test-Results.pdf](docs/testing/Test-Results.pdf) |
| Sample timetables | [output/timetable.txt](output/timetable.txt), [output/timetable.csv](output/timetable.csv) |
| Sample classroom request email | [output/classroom_request_SENG201.txt](output/classroom_request_SENG201.txt) |
