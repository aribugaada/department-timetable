# Manual test scenarios (TC-01 to TC-14)

Each scenario has a menu-input file in `tests/inputs/`. Run it from the repository root after compiling:

```
javac -d out src/*.java
java -cp out Main <data folder> --echo < tests/inputs/<file>.txt
```

On Windows PowerShell, use `Get-Content tests\inputs\<file>.txt | java -cp out Main <data folder> --echo` instead.
The outputs of our last run are in `output/tests/`.

| TC | Scenario | Rules | Data folder | Input file | Expected result |
|---|---|---|---|---|---|
| TC-01 | Successful automatic assignment | HC-01..HC-09 | `data` | tc01-successful-assignment.txt | `[OK] SENG101-T Mon 09:00-12:00 A101`; Year 1 grid shows it in all three slots |
| TC-02 | Instructor conflict | HC-01 | `data` | tc02-tc03-conflicts-trace.txt | Trace of SENG203-T: `Mon 09:00-12:00 A102 -> HC-01 Dr. Kaya already teaches SENG101-T` |
| TC-03 | Room conflict | HC-02 | `data` | tc02-tc03-conflicts-trace.txt | Trace of SENG203-T: `Mon 09:00-12:00 A101 -> HC-02 A101 is used by SENG101-T` |
| TC-04 | Year-group conflict | HC-03 | `data/tests/tc14-multi` | tc04-year-group-conflict.txt | Trace of M103-T: `Mon 09:00-11:00 A101 -> HC-03 Year 1 already has M102-T` |
| TC-05 | Insufficient room capacity | HC-05 | `data` | tc05-room-capacity.txt | `[FAIL] SENG101-L HC-05: no laboratory with capacity >= 70`, NO ROOM; trace of SENG203-L rejects B201 (30 seats) |
| TC-06 | Unavailable instructor | HC-07 | `data` | tc06-tc07-tc10-unscheduled.txt | `[FAIL] SENG305-T Fixed time Fri 09:00-12:00 violates HC-07` (Dr. Sahin unavailable Friday) |
| TC-07 | Fixed-time course | HC-08 | `data` | tc06-tc07-tc10-unscheduled.txt | `[OK] SENG301-T Wed 13:00-16:00 A101 (fixed by request)` |
| TC-08 | Theory before laboratory | SC-01 | `data/tests/tc08-sc01` | tc08-theory-before-lab.txt | LAB101-L skips Monday/Tuesday candidates for SC-01 and is placed Wed 11:00-13:00, after its theory; LAB102-L (request LAB_BEFORE_THEORY) may stay on Mon 09:00 |
| TC-09 | Alternative room or time slot | HC-02, HC-01 | `data` | tc09-alternative-slot.txt | SENG201-T is not placed at the first candidate; the trace lists rejected candidates and it is assigned Tue 09:00-12:00 A101 (its preferred time) |
| TC-10 | Unscheduled course session | HC-07 | `data/checks` | tc10-exhausted-checks.txt | `[FAIL] CHK101-T All 90 candidates rejected`, listed as CONSTRAINT |
| TC-11 | Classroom request email | 3.10 | `data` | tc11-classroom-request.txt | Suggested time Tuesday 12:00-14:00 for SENG201-L; email saved to `output/classroom_request_SENG201.txt` |
| TC-12 | Invalid input data | 3.7 | `data/tests/tc12-invalid` | tc12-invalid-input.txt | 17 warnings with file and line (bad day, negative hours, missing file, unknown room…); no crash; generation refused because no rooms were loaded |
| TC-13 | Manual timetable modification | 3.9 | `data` | tc13-manual-modification.txt | Move SENG203-L to Tue 09:00 B202 rejected (HC-02); Wed 09:00 B202 accepted; SENG401-T removed (REMOVED) and a new place on Fri 10:00 gives the SC-01 warning and is not applied |
| TC-14 | Multiple simultaneous constraints | HC-01..HC-09, SC-01..SC-03 | `data/tests/tc14-multi` | tc14-multiple-constraints.txt | 12 of 13 sessions scheduled; M101-T fails HC-09 (A101 unavailable Tue 13-17); one SC-02 warning for M202-T; `output/timetable.csv` saved |

## Datasets
- `data/` — sample data of the project description (Section 4), plus one preferred request (SENG201-T Tue 09).
- `data/checks/` — an instructor free only on Friday morning while that slot is taken: every candidate is rejected.
- `data/tests/tc08-sc01/` — fixed theory on Wednesday; one course with the LAB_BEFORE_THEORY request.
- `data/tests/tc12-invalid/` — faulty records in every file; `rooms.csv` is missing on purpose.
- `data/tests/tc14-multi/` — fixed times, required and preferred rooms, a preferred time, unavailable instructors and rooms, instructor preferences.
