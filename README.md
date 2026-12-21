# Leetlog

Leetlog is a desktop application for tracking the LeetCode problems you've solved — what each one was, how it was solved, how efficient the solution is, and what still deserves a second look.

Rather than letting solved problems live scattered across folders, old repos, and half-remembered notes, Leetlog keeps them in one searchable, filterable place.

![Leetlog](docs/screenshot.png)

## Overview

Every problem you solve gets logged with its number, title, difficulty, topics, the date it was solved, its time and space complexity, and any notes you want to keep — mistakes made, edge cases to remember, a cleaner approach to come back to.

Two flags on each entry turn that log into an actual review list, not just a record:

- **Optimal Pending** — solved, but a better approach is already known and hasn't been written yet.
- **Needs Review** — something about the solution is worth a second look.

A streak counter (current and best) tracks daily solving consistency, and topics are fully user-managed — add, rename, or delete them as your own practice evolves, rather than being locked into a fixed list.

## Features

- Log solved problems with number, title, difficulty, topics, date, complexity, and notes
- Flag problems as *Optimal Pending* or *Needs Review*
- Track a daily solving streak, current and best
- Search and filter by title, difficulty, or topic — combinable, applied live
- Manage topics directly from the app: add, rename, delete
- Notes preview in the table, with a click-to-expand popup for the full text
- Input validation throughout, so nothing malformed ever gets saved

## Tech stack

- **Java 17**
- **JavaFX** for the desktop interface
- **Maven** for builds
- **Gson** for local JSON persistence — no server, no account, no network access required

## Getting started

Requires Java 17+ and Maven.

```bash
mvn javafx:run
```

The data file is created and seeded automatically on first run.

## Data

All data is stored locally in a single JSON file, read on startup and written on every change. There's no external service involved — everything stays on your machine. The file can also be edited directly (for example, by an AI assistant with file access) to add or update several problems at once; it just needs to stay valid JSON in the existing shape, and the app should be closed while editing it directly.
