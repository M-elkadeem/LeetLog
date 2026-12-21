# Leetlog

A desktop app for tracking the LeetCode problems I've solved — built with Java and JavaFX.

![Leetlog screenshot](docs/screenshot.png)

## What it does

- Keeps a list of solved problems: number, title, difficulty, topics, date solved, time/space complexity, and free-text notes.
- Two review flags per problem: **Optimal Pending** (solved, but a better approach is known) and **Needs Review** (worth a second look).
- Topics aren't a fixed list — they can be added, renamed, or deleted from the running app. A topic that's still in use by a problem can't be deleted (it has to be re-tagged or renamed first).
- A stats bar showing total problems solved, how many are pending/need review, and a daily streak (current streak and longest streak, based on consecutive `dateSolved` days).
- A filter bar: search by title, filter by difficulty, filter by topic, "pending only", "needs review only" — all combinable, and applied live as you type/select.
- A table view with sortable/resizable columns, including a **Notes** column that shows a short preview; clicking a note with text opens the full note in a small read-only popup.
- Add / Edit / Delete a problem through a dialog, with validation that keeps bad input (empty title, no topics selected, a future date, etc.) from being saved, whether through the dialog or by typing garbage.
- "Mark Optimal Done" button to clear the pending flag once a problem's been reworked.

## How it's built

- **Java 17**, built with **Maven**.
- Data is stored as a single JSON file, `problems.json`, in the project root (one file holds both the topic list and the problem list). It's read on startup and written on every change — no separate database.
- [Gson](https://github.com/google/gson) handles the JSON, with a small custom adapter for `java.time.LocalDate` (Gson has no built-in support for it).
- The code is split into layers:
  - `model/` — `Problem`, `Topic`, `Difficulty`. Plain Java, no framework dependencies at all — these classes don't know JavaFX or JSON exist. Constructors/setters validate everything so a `Problem` or `Topic` can't exist in a broken state.
  - `repository/` — reads and writes `problems.json`. `JsonDataStore` owns the actual file; `JsonProblemRepository` and `JsonTopicRepository` are thin wrappers around it so both problems and topics are written to (and read from) the same file consistently. There's also a second, parallel `SerializedProblemRepository` using Java's built-in object serialization instead of JSON — kept as a reference/practice implementation, not used by the running app.
  - `service/` — business rules on top of the repositories: duplicate-problem checks, not-found checks, filtering/searching, statistics (including the streak calculation), and topic rules (blocking deletion of an in-use topic, cascading a topic rename onto every problem that uses it).
  - `metadata/` — a small seam (`ProblemMetadataSource`) for later hooking up an external source of problem info by number; currently has only a no-op implementation.
  - `ui/` — the JavaFX window: `MainApp` (the main table/toolbar/filters/stats), `ProblemDialog` (add/edit form), `TopicManagerDialog` (add/rename/delete topics), and `Launcher` (a tiny entry point so IntelliJ's Run button works around a JavaFX module-path quirk).
- Only `ui/` is allowed to import `javafx.*` — everything below it is plain Java, so the data layer could be reused with a completely different front end without changes.
- Custom unchecked exceptions (`DuplicateProblemException`, `ProblemNotFoundException`, `TopicInUseException`) represent expected business-rule failures, kept distinct from real bugs/crashes.

## Running it

```
mvn javafx:run
```

or, from IntelliJ, run the `Launcher` class (running `MainApp` directly triggers a "JavaFX runtime components are missing" error due to how the JVM launcher checks classes that extend `Application` directly).

`problems.json` is not committed to this repo (see `.gitignore`) — it's a personal, ever-changing data file rather than source code. The app creates/seeds it automatically on first run if it doesn't exist.

## Editing the data directly

Since everything is stored in one plain `problems.json` file, it can also be edited outside the app — including by an AI assistant with file access, to add or update several problems at once instead of going through the Add/Edit dialog one by one. The file just needs to stay valid JSON matching the existing shape (a `topics` list and a `problems` list), and the app should be closed while it's being edited directly, so it doesn't get overwritten on the next save.
