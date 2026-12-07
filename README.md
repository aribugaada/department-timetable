# Department Course Timetable Management System — SENG 271 Team [XX]

| Member | GitHub |
|---|---|
| [Name Surname] | [username] |
| [Name Surname] | [username] |

## Requirements
JDK 21 or 25. No external libraries.

## Build and run (from the repository root)

```
javac -d out src/*.java
java -cp out Main            # uses the data/ folder
java -cp out Main data/checks # second dataset: shows a session that exhausts every candidate
```

Add `--echo` when piping input from a file, so the typed choices appear in the saved output:

```
printf '1\n2\n3\n2\n5\n0\n' | java -cp out Main --echo > output/demo-run.txt
```

## Demo steps (Code v4)
1. Option **1** loads `data/instructors.txt`, `data/rooms.csv`, `data/courses.csv`, `data/constraints.txt` and prints counts and warnings.
2. Option **2** generates the timetable (fixed-time requests first, then the remaining sessions).
3. Option **3** shows the weekly grid of a year group (enter 1–4).
4. Option **4** lists all scheduled sessions; option **5** lists unscheduled sessions with problem type and reason.
5. Option **9** prints the decision trace of one session (every rejected candidate and the rule that rejected it).
6. Option **8** saves everything to `output/timetable.txt`.

Options 6 (modify an assignment) and 7 (classroom request email) are planned for Code v5 and v6.

## Input formats
| File | Format | Fields |
|---|---|---|
| `courses.csv` | CSV | code,title,year,instructorId,theoryHours,labHours,students |
| `rooms.csv` | CSV | id,type,capacity,unavailable periods (`Day HH-HH` separated by `\|`) |
| `instructors.txt` | Text, `;`-separated | id;name;unavailable periods (`Day HH-HH`, comma-separated);preferred times |
| `constraints.txt` | Text, `;`-separated | course;T or L;FIXED_TIME or REQUIRED_ROOM;value;MANDATORY or PREFERRED |

Lines starting with `#` are comments. Faulty records are skipped with a warning that names the file and line.
