# Leetlog

A desktop app for tracking the LeetCode problems I've solved — built with Java and JavaFX.

## What it does

- Keeps a list of solved problems: number, title, difficulty, topics, date solved, time/space complexity, and free-text notes.
- Two review flags per problem:
  - **Optimal Pending** — solved, but a better approach is known and not yet written.
  - **Needs Review** — worth a second look (a bug, an unclear bit of logic, a title/number mismatch, etc).
- Topics aren't a fixed list — they can be added, renamed, or deleted from the running app, starting from 20 defaults. A topic still in use by a problem can't be deleted; it has to be re-tagged or renamed first.
- A stats bar: total problems solved, how many are pending/need review, and a daily streak (current streak and longest streak, based on consecutive `dateSolved` days).
- A filter bar: search by title, filter by difficulty, filter by topic, "pending only", "needs review only" — all combinable, applied live as you type or select.
- A table with sortable/resizable columns, including a **Notes** column that shows a short preview; clicking a note with text opens the full note in a small read-only popup.
- Add / Edit / Delete a problem through a dialog, with validation that keeps bad input (empty title, no topics selected, a future date, etc.) from being saved — whether it comes through the dialog or someone just mashing the keyboard.
- "Mark Optimal Done" button to clear the pending flag once a problem's been reworked.

## Project structure

```
Leet_code/
├── pom.xml
├── problems.json              (the data file — not committed, see below)
└── src/main/java/com/yourname/leetcodetracker/
    ├── model/                 Problem, Topic, Difficulty
    ├── repository/            JSON persistence
    │   ├── JsonDataStore.java         owns problems.json
    │   ├── JsonProblemRepository.java
    │   ├── JsonTopicRepository.java
    │   ├── LocalDateAdapter.java      Gson <-> LocalDate
    │   ├── RepositoryException.java
    │   └── SerializedProblemRepository.java   (practice-only, unused by the app)
    ├── service/               business rules
    │   ├── ProblemService.java
    │   ├── TopicService.java
    │   ├── Statistics.java
    │   └── DuplicateProblemException.java, ProblemNotFoundException.java, TopicInUseException.java
    ├── metadata/              seam for a future external lookup (currently a no-op)
    │   ├── ProblemMetadataSource.java
    │   ├── ProblemMetadata.java
    │   └── ManualProblemMetadataSource.java
    └── ui/                    JavaFX front end
        ├── MainApp.java               table, toolbar, filters, stats
        ├── ProblemDialog.java         add/edit form
        ├── TopicManagerDialog.java    add/rename/delete topics
        └── Launcher.java              entry point (see "Running it")
```

## Architecture

Each layer only talks to the one below it, and only `ui/` is allowed to import `javafx.*`. That means `model/`, `repository/`, `service/` and `metadata/` are plain Java with no framework dependencies at all — the data layer could be driven by a completely different front end without touching any of it.

```mermaid
flowchart TD
    UI["ui/<br/>MainApp · ProblemDialog · TopicManagerDialog"]
    SERVICE["service/<br/>ProblemService · TopicService · Statistics"]
    MODEL["model/<br/>Problem · Topic · Difficulty"]
    REPO["repository/<br/>JsonDataStore · JsonProblemRepository · JsonTopicRepository"]
    META["metadata/<br/>ProblemMetadataSource (seam, currently a no-op)"]
    JSON[("problems.json")]

    UI --> SERVICE
    SERVICE --> MODEL
    SERVICE --> REPO
    SERVICE -.-> META
    REPO --> MODEL
    REPO --> JSON
```

- **model** — `Problem`, `Topic`, `Difficulty`. Constructors and setters validate everything, so a `Problem` or `Topic` can't exist in a broken state.
- **repository** — reads and writes `problems.json`. `JsonDataStore` owns the file itself (one JSON document holding both the topic list and the problem list); `JsonProblemRepository` and `JsonTopicRepository` are thin wrappers around that one shared store, so neither can silently overwrite the other's data.
- **service** — duplicate/not-found checks, searching and filtering, statistics (including the streak calculation), and topic rules (blocking deletion of an in-use topic, cascading a rename onto every problem that uses the old name). Custom unchecked exceptions (`DuplicateProblemException`, `ProblemNotFoundException`, `TopicInUseException`) represent these expected failures, kept distinct from real bugs.
- **metadata** — a small seam (`ProblemMetadataSource`) meant for hooking up an external source of problem info by number later; only a no-op implementation exists right now.
- **ui** — the JavaFX window. `Launcher` is a tiny extra entry point, separate from `MainApp`, so IntelliJ's Run button works around a JavaFX module-path quirk (`MainApp` extends `Application` directly, which trips a launcher check that `Launcher` skips).

## Data format

Everything lives in one JSON file, `problems.json`, read on startup and written on every change — no separate database. It's a single document shaped like this:

```json
{
  "topics": [ { "name": "Array" }, { "name": "Linked List" }, ... ],
  "problems": [
    {
      "number": 3,
      "title": "Longest Substring Without Repeating Characters",
      "difficulty": "MEDIUM",
      "topics": [ { "name": "Hash Table" }, { "name": "Sliding Window" } ],
      "dateSolved": "2026-06-13",
      "timeComplexity": "O(n)",
      "spaceComplexity": "O(min(n,m))",
      "optimalPending": false,
      "needsReview": false,
      "notes": "...",
      "url": "https://leetcode.com/problems/longest-substring-without-repeating-characters/"
    }
  ]
}
```

[Gson](https://github.com/google/gson) handles the (de)serialization, with a small custom `TypeAdapter` for `java.time.LocalDate` since Gson has no built-in support for it.

## Editing the data directly

Since it's all one plain JSON file, `problems.json` can also be edited outside the app — including by an AI assistant with file access, to add or update several problems at once instead of going through the Add/Edit dialog one by one. The file just needs to stay valid JSON matching the shape above, and the app should be closed while it's being edited directly, so it doesn't get overwritten on the next save.

## Running it

**Requirements:** Java 17+, Maven.

```
mvn javafx:run
```

or, from IntelliJ, run the `Launcher` class — running `MainApp` directly triggers a "JavaFX runtime components are missing" error, for the module-path reason mentioned above.

`problems.json` is not committed to this repo (see `.gitignore`) — it's a personal, ever-changing data file, not source code. The app creates and seeds it automatically (with the 20 default topics) on first run if it doesn't exist.
