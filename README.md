# AI Study Companion (Java Swing)

Run: double-click `run.bat` (Windows) or `./run.sh` (Linux/macOS). JDK 11+ required.
IntelliJ: open folder, mark `src` as Sources Root, run class `Main` (working directory = project folder).

Demo login: press "Try the Demo Account" (Student ID `demo`, password `demo123`) - loads sample data.
Optional: copy FlatLaf jar into `lib/` for the flat look (auto-detected).

Data is stored per student in `data/<studentId>/` (text files). Passwords are salted SHA-256 hashes in `data/users.txt`.

Pages: Dashboard (image carousel), Performance Analytics, Assessments, Study Planner, Deadlines, Recommendations,
Subjects & Topics, Goals & Flashcards, Self Quiz, Documents, AI Tutor, Focus Timer, Student Profile, Settings.

New in v4:
- Sounds (no audio files needed, tones are synthesised): click sounds (4 styles), timer-finished alarm (6 sounds,
  repeat 1-5), quiz right/wrong/finish sounds, volume. Any click stops a ringing alarm.
- Deadlines page: assignments / exams / projects + goal dates, overdue / today / this week filters, month calendar,
  bell + start-up alerts, dashboard card.
- Self Quiz: your own question bank and/or auto-made questions from flashcards, optional per-question time limit,
  instant feedback, review, history chart; results can be added to Assessments so analytics learn from them.
- Settings: 6 colour themes (2 dark), sound options, timer lengths, auto-start, deadline alerts. Saved per student.
- Focus timer: daily target progress, streak, Space = start/pause, countdown in the window title.
Images live in `resources/images/`.

New in v5:
- Profile picture: Student Profile page -> click the photo or "Upload Photo" (JPG/PNG/GIF/BMP). The picture is cropped
  to a square, saved as `data/<studentId>/profile.png` and shown on the profile card, header and sidebar. "Remove" deletes it.
- More personal information: phone, date of birth, gender, city, home address, roll / registration number,
  university, guardian name + phone, and an "About me" text. Saved in `students.txt` (old files still load).
- The sign-in window now has the same size as the main window (see `AppConstants.WINDOW_WIDTH / WINDOW_HEIGHT`).
