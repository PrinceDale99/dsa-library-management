# Library Management System (v1, console)

A Java console application that manages a single library's books, borrowers and borrowing transactions. It is the final project for our Data Structures and Algorithms course (Group 2).

Every data structure in the program is written from scratch. The core logic uses no `java.util` collections such as `ArrayList` or `HashMap`. The system applies 12 DSA topics, and each one is tied to a feature where it makes that feature faster or simpler.

**Status:** v1 is the console version, with every core feature working and tested. The planned v2 adds a Java Swing window on top of the same core; see the [Roadmap](#roadmap).

## Contents

- [Features](#features)
- [Quick start](#quick-start)
- [DSA topics and where they are used](#dsa-topics-and-where-they-are-used)
- [Project structure](#project-structure)
- [How it works](#how-it-works)
- [Testing](#testing)
- [Roadmap](#roadmap)
- [Documentation](#documentation)

## Features

- **Books:** add, edit and delete books, with undo for the most recent changes.
- **Search:** by ISBN, by title (including the first words of a title) and by author. A title with a typo gets "Did you mean...?" suggestions.
- **Lists:** all books sorted by title, author, year, category or availability, or the books in one category.
- **Borrowers:** register borrowers and see each one's full borrowing history.
- **Borrowing:** 14-day loans, at most 3 books per borrower, no borrowing while a book is overdue, and a fine of PHP 5 per day late.
- **Reshelving cart:** a returned copy waits in the cart and becomes available again only after it is reshelved, in the order it was returned.
- **Reports:** overdue loans (most overdue first), borrowing records in a date range, and "readers also borrowed" recommendations.
- **Saving:** data is kept in plain text files. Each change is written to a journal right away, so nothing is lost if the program is closed suddenly.
- **Demo data:** the first run creates 20 books, 5 borrowers and about a month of loans, 2 of them overdue. A simulated clock (menu option 9) moves the date forward to show due dates and fines.

## Quick start

You need a Java Development Kit (JDK), version 17 or newer.

**Windows:** double-click `run.bat`, or from a terminal:

```
run.bat            start (loads saved data, or creates the demo data)
run.bat --fresh    start from the demo data
```

**macOS / Linux:**

```
./run.sh
./run.sh --fresh
```

**By hand:**

```
javac -d out src/lms/ds/*.java src/lms/model/*.java src/lms/core/*.java src/lms/app/*.java
java -cp out lms.app.Main
```

**Eclipse:** choose File > Import > General > Existing Projects into Workspace, select this folder, and click Finish. Ready-made run configurations are in `eclipse-launch/`: the console with saved data, the console with fresh demo data, and the test suite. Type menu choices into Eclipse's Console view.

The main menu:

```
=== LIBRARY MANAGEMENT SYSTEM ===   Today: 2026-12-08
 1. Books (add, edit, delete, undo)
 2. Search books
 3. List books
 4. Borrowers
 5. Borrow a book
 6. Return a book
 7. Reshelve returned books
 8. Reports
 9. Advance date (demo)
 0. Exit
```

The [user guide](docs/USER_GUIDE.md) walks through every option and has a 5-minute demo script.

## DSA topics and where they are used

| Topic | Class | Used for | Why this structure |
|---|---|---|---|
| Arrays | `DynamicArray` | Book catalog; transaction log | O(1) access by index; merge sort and binary search work on arrays |
| Hashing | `HashTable` | ISBN, borrower ID, category, author word and active-loan lookups | O(1) average lookups instead of scanning |
| Linked list | `SinglyLinkedList` | Each borrower's history | A history only grows at the end; a tail pointer makes that O(1) |
| Stack | `ArrayStack` | Undo add, edit and delete | The most recent change is undone first (last in, first out) |
| Queue | `LinkedQueue` | Reshelving cart | First returned, first reshelved (first in, first out) |
| Heap | `MinHeap` | Loans by due date; overdue report | The earliest due loan is always on top; indexed for O(log n) removal |
| Trees (AVL) | `AVLTree` | Title index; one tree per category | Always sorted; rotations keep it balanced |
| Recursion | `AVLTree`, `MergeSort` | Tree operations; merge sort | Trees and divide-and-conquer are defined recursively |
| Sorting | `MergeSort` | Sort by any field | Always O(n log n), and stable |
| Searching | `BinarySearch` | Records in a date range | The log is already in date order, so O(log n) to find the start |
| Graphs + BFS | `Graph` | "Readers also borrowed" | Books linked by shared readers; BFS lists the closest first |
| Dynamic programming | `EditDistance` | "Did you mean...?" | Edit distance between a query and each title, two rows of memory |

The full reasoning for each choice, with pseudocode and a complexity analysis, is in [docs/DOCUMENTATION.md](docs/DOCUMENTATION.md).

## Project structure

```
dsa-library-management/
├── src/lms/
│   ├── ds/       11 data structures and algorithms, written from scratch
│   ├── model/    Book, Borrower, Transaction
│   ├── core/     Library (all rules and indexes), DataStore (saving), SeedData (demo data)
│   └── app/      Main: the console menu
├── test/         LibraryTests: 55 checks, no external libraries
├── docs/         Full documentation and user guide
├── eclipse-launch/   Eclipse run configurations
├── run.bat, run.sh               build and run
└── run-tests.bat, run-tests.sh   build and test
```

## How it works

```mermaid
flowchart TD
    M["Console menu<br/>lms.app.Main"] --> L["Library<br/>rules, indexes, undo"]
    L --> DS["Data structures (lms.ds)<br/>HashTable, AVLTree, MinHeap, Graph, ..."]
    L --> S["DataStore<br/>snapshot + journal in data/"]
```

`Main` only reads input and prints results. Every rule lives in the `Library` class, which owns all the data structures and keeps them in sync: one book object is shared by the ISBN hash table, the title AVL tree, the catalog array, the category index and the author index.

Data is saved in the `data/` folder as pipe-separated text files. Each change is appended to `journal.txt` as one line, for example `BORROW|2023-00101|9780451524935`. On exit, a full snapshot is written and the journal is emptied. On startup, the snapshot is loaded and the journal is replayed.

## Testing

```
run-tests.bat      (Windows)
./run-tests.sh     (macOS / Linux)
```

`test/LibraryTests.java` runs 55 checks:

- **20 functional tests** on the demo data: search, typo suggestions, sorting, the borrowing rules, fines, the reshelving order, recommendations, date ranges, undo, and save-and-reload.
- **5 input validation tests:** blank fields, duplicate ISBNs, impossible years, and changes that would break the copy counts are refused with a message.
- **16 safety checks:** over-long or odd input is refused; a half-written journal line is skipped; an old journal is not applied twice; a damaged or inconsistent save is refused with the file and line named; the faster hash table, heap and merge sort match slow reference versions on random data.
- **14 data structure checks** that compare each structure and optimization with a slower, obviously correct version, for example the two-row edit distance against the full DP table on 3,000 random string pairs.

All 55 pass.

## Roadmap

| Version | Status | Contents |
|---|---|---|
| v1.0 | Done | Console app, all 12 DSA topics, optimizations, journal saving, test suite |
| v2.0 | Planned | Java Swing window on top of the same `Library` class, with tabs for books, borrowers, borrowing and reports. `Library` already exposes change counters so the window can redraw only what changed. |
| Later | Ideas | A trie for searching by part of an author's name; user accounts; barcode scanning |

## Documentation

- [docs/DOCUMENTATION.md](docs/DOCUMENTATION.md): the full project documentation (problem, objectives, scope, data structures, algorithms, pseudocode, 7 detailed flowcharts, complexity, implementation, testing).
- [docs/USER_GUIDE.md](docs/USER_GUIDE.md): every menu option, and a demo script.
- [CHANGELOG.md](CHANGELOG.md): what is in each version.

## Limitations

- One library branch; one person running the program at a time.
- No barcode scanner, no online reservations, no user accounts.
- Data is stored in text files, not a database. This is deliberate: the point of the project is that our own data structures do the searching, sorting and indexing.
