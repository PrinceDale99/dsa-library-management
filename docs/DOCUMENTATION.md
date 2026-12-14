# Library Management System: Project Documentation

DSA Final Project, Group 2. Version 1.0 (console).

1. [Introduction](#1-introduction)
2. [Problem Statement](#2-problem-statement)
3. [Objectives](#3-objectives)
4. [Scope and Limitations](#4-scope-and-limitations)
5. [Data Structures Used](#5-data-structures-used)
6. [Algorithms Used](#6-algorithms-used)
7. [Pseudocode](#7-pseudocode)
8. [Complexity Analysis](#8-complexity-analysis)
9. [Program Implementation](#9-program-implementation)
10. [Testing and Results](#10-testing-and-results)

---

## 1. Introduction

The Library Management System is a Java console program that manages a single library's books, borrowers and borrowing transactions. This document describes version 1.0, the console version. Version 2.0 will add a Java Swing window on top of the same core code (section 9.1).

Every data structure in the program is written by the group from scratch. The core logic uses no `java.util` collections such as `ArrayList` or `HashMap`. The system applies 12 DSA topics, and each one is tied to a specific feature where it makes that feature faster or simpler.

## 2. Problem Statement

Libraries need efficient management of books and borrowing transactions. A library has to know at all times which books it owns, where each copy is, who has it, and when it is due back. When this is done on paper or in a plain spreadsheet:

- Finding one book means scanning the whole list.
- Nobody can quickly see which loans are overdue or how much is owed in fines.
- A borrower's past loans are scattered across many pages.
- A typo in a title search returns nothing, with no hint about what the user meant.
- Returned books pile up with no clear order for putting them back on the shelf.

The system keeps each kind of record in the data structure that matches how it is used. ISBN lookups take constant time, titles stay in alphabetical order automatically, overdue loans are always ranked by due date, and each borrower's history is kept in order.

## 3. Objectives

**General objective.** To develop a library management system that applies appropriate data structures and algorithms to manage books, borrowers and borrowing transactions efficiently.

**Specific objectives.** The system shall:

1. Add, edit and delete books, with an undo feature.
2. Search books by title or ISBN, including partial titles and titles with typos, and by author.
3. Sort books by category, and also by title, author, year or availability.
4. Register and track borrowers.
5. Record borrowing and returning of books, computing due dates and late fines.
6. Maintain each borrower's full borrowing history.
7. Report overdue loans and find borrowing records within a date range.
8. Apply at least 8 DSA topics, each chosen for a stated reason.

## 4. Scope and Limitations

### 4.1 Scope

- **Book inventory:** add, edit and delete books, and track the copies on the shelf, on loan and waiting to be reshelved.
- **Borrowing and returning:** 14-day loans and a fine of PHP 5 per day late.
- **Search and sorting** for the book catalog.
- **Borrowing records:** each borrower's history, records by date range and an overdue report.
- **Reshelving cart** for returned books, and "readers also borrowed" recommendations.

**Rules the system enforces:**

- A borrower can hold at most 3 books at a time.
- A borrower with an overdue book cannot borrow until it is returned.
- A borrower cannot hold two copies of the same title.
- A returned copy goes to the reshelving cart and becomes available only after it is reshelved.
- A book cannot be deleted while any of its copies is on loan or in the cart.

### 4.2 Limitations

- No barcode scanner: ISBNs and borrower IDs are typed in.
- No online reservations: a book can only be borrowed when a copy is on the shelf.
- A single library branch only.
- No user accounts or passwords: the program assumes a librarian is the one using it.
- Data is saved in plain text files, not a database, so only one person should run the program at a time.
- Console interface only in v1. A graphical window is planned for v2.
- The date is simulated: menu option 9 moves the clock forward to demonstrate due dates and fines.

## 5. Data Structures Used

The program uses 8 data structures, all in the `lms.ds` package.

| Data structure | Class | Used for | Why it was chosen |
|---|---|---|---|
| Array (dynamic) | `DynamicArray` | Book catalog; chronological transaction log | O(1) access by index. Merge sort and binary search both work on arrays. It doubles in size when full, so adding is O(1) amortized. |
| Hash table (separate chaining) | `HashTable` | ISBN to book; borrower ID to borrower; category, author-word and active-loan indexes | Looking up a book by ISBN is the most common operation; hashing makes it O(1) on average instead of an O(n) scan. The table doubles at a load factor of 0.75 to keep chains short. |
| Singly linked list | `SinglyLinkedList` | Each borrower's borrowing history | A history only grows at the end and is read from start to finish. A tail pointer makes adding O(1), with no resizing or copying. |
| Stack | `ArrayStack` | Undo add, edit and delete | Undo must reverse the most recent change first: last in, first out. |
| Queue | `LinkedQueue` | Reshelving cart | The first book returned is the first one put back on the shelf: first in, first out. |
| Min-heap (priority queue) | `MinHeap` | Active loans ordered by due date; overdue report | The loan due soonest is always on top, so the overdue report reads only the overdue loans. A hash table remembers each loan's position, so a returned loan is removed at once in O(log n). |
| AVL tree (self-balancing BST) | `AVLTree` | Title index; one small tree per category | An in-order traversal lists titles A to Z with no sorting step. Rotations keep the height near log2 n even when books are added in alphabetical order, which would turn a plain BST into a linked list. |
| Graph (adjacency list) | `Graph` | "Readers also borrowed" | Books are vertices, and two books are connected when one person borrowed both. Each book's neighbours are kept in a hash set, so a duplicate edge is detected in O(1). |

Each book object is stored once and shared by several indexes: the ISBN hash table, the title AVL tree, the catalog array (with a position table for O(1) removal), the category index and the author index. Adding, editing or deleting a book updates all of them in the `Library` class, so they always agree.

## 6. Algorithms Used

| Algorithm | Where | Used for | Why it was chosen |
|---|---|---|---|
| Merge sort (recursive) | `MergeSort.sort` | Sorting books by author, year, category or availability; borrowers by name | Always O(n log n), while quick sort can degrade to O(n²). It is stable, so sorting the A-to-Z list by category keeps titles alphabetical inside each category. |
| Binary search (lower bound) | `BinarySearch.lowerBound` | Borrowing records in a date range | The transaction log is added to in time order, so it is already sorted by date. Binary search finds the start of the range in O(log n). |
| Linear search | `Library.searchByAuthor` | Searching by part of an author's name | A whole author-name word is looked up in the author index first. Only part of a word (such as "orw") falls back to checking every book once. |
| Hashing | `HashTable.put`, `get` | All key lookups | The hash function maps a key to a bucket in O(1); collisions are chained. |
| Recursive tree traversal and prefix search | `AVLTree.inOrder`, `prefixSearch` | A-to-Z listing; title search by the first words | In-order traversal visits nodes in sorted order. Prefix search skips every branch that cannot match. |
| AVL rotations | `AVLTree.rebalance` | Keeping the trees balanced | Single and double rotations restore balance after each insert or delete, keeping operations O(log n). |
| Heap sift-up and sift-down | `MinHeap.insert`, `poll`, `remove` | Adding and removing loans | Each moves an item along one root-to-leaf path: O(log n). |
| In-order heap read | `MinHeap.smallestWhile` | Overdue report | A small helper heap of positions visits the main heap in sorted order without copying it, stopping at the first loan that is not overdue: O(k log k). |
| Breadth-first search | `Graph.bfs` | Recommendations up to 2 steps away | BFS visits books in order of distance, so the most closely related books come first. |
| Dynamic programming: edit distance | `EditDistance.compute`, `prefixDistanceWithin` | "Did you mean...?" | The distance between two strings builds on the distances of shorter prefixes. A table computes each pair once in O(m × n). Only two rows are kept (O(n) space), one run covers every prefix of a title, and the run stops early once a title is clearly too far away. |
| Journal replay | `DataStore` | Saving and loading | Each change is appended as one line (O(1)); loading replays the lines through the normal `Library` methods, so saved data always follows the same rules as live data. |

## 7. Pseudocode

### 7.1 Borrow a book

```
BORROW(borrowerId, isbn)
    borrower <- borrowers.get(borrowerId)            // hash table, O(1)
    book     <- booksByIsbn.get(isbn)                // hash table, O(1)
    if borrower = null or book = null then ERROR "not found"
    if book.available = 0 then ERROR "no copy on the shelf"
    if borrower.activeLoans.size = 3 then ERROR "limit reached"
    for each t in borrower.activeLoans do            // hash table, at most 3
        if t.due < today then ERROR "has an overdue book"
    if borrower.activeLoans.get(isbn) exists then ERROR "already has this book"
    // all checks passed: nothing has been changed before this point
    for each t in borrower.history do
        graph.addEdge(t.isbn, isbn)                  // "also borrowed" link
    tx <- new Transaction(nextId, isbn, borrowerId, today, today + 14)
    transactionLog.append(tx)                        // array, stays in date order
    borrower.history.addLast(tx)                     // O(1) with tail pointer
    borrower.activeLoans.put(isbn, tx)               // hash table, O(1)
    dueHeap.insert(tx)                               // O(log n)
    book.available <- book.available - 1
    journal.append("BORROW|" + borrowerId + "|" + isbn)
    return tx
```

### 7.2 Return a book

```
RETURN(borrowerId, isbn)
    loan <- borrower.activeLoans.get(isbn)           // hash table, O(1)
    if loan = null then ERROR "no active loan"
    loan.returnDate <- today
    loan.fine <- max(0, today - loan.due) * 5
    borrower.activeLoans.remove(isbn)                // O(1)
    dueHeap.remove(loan)                             // indexed heap, O(log n)
    book.inReshelving <- book.inReshelving + 1
    reshelvingCart.enqueue(book)                     // FIFO queue
    journal.append("RETURN|" + borrowerId + "|" + isbn)
```

### 7.3 AVL prefix search (recursive)

```
PREFIX(node, p, out)
    if node = null then return
    if node.key > p then PREFIX(node.left, p, out)
    if node.key starts with p then out.add(node.value)
    if node.key < p or node.key starts with p then PREFIX(node.right, p, out)
```

### 7.4 Merge sort (recursive, stable)

```
MERGESORT(a, lo, hi)
    if lo >= hi then return                          // base case
    mid <- (lo + hi) / 2
    MERGESORT(a, lo, mid)
    MERGESORT(a, mid + 1, hi)
    MERGE(a, lo, mid, hi)        // on a tie, take from the left half: stable
```

### 7.5 Binary search: first record on or after a date

```
LOWERBOUND(log, from)
    lo <- 0 ; hi <- log.size
    while lo < hi do
        mid <- (lo + hi) / 2
        if log[mid].borrowDate < from then lo <- mid + 1
        else hi <- mid
    return lo        // then read forward until borrowDate > to
```

### 7.6 Overdue report (heap read in order)

```
OVERDUE()
    frontier <- new min-heap of positions ; frontier.insert(0)   // the root; no copy
    while frontier not empty do
        i <- frontier.poll() ; t <- dueHeap[i]       // earliest due date left
        if t.due >= today then stop                  // all the rest are due later
        output t                                     // the heap holds only active loans
        frontier.insert(2i + 1) ; frontier.insert(2i + 2)   // its children
```

### 7.7 Breadth-first search for recommendations

```
BFS(start, maxDist)
    dist[start] <- 0 ; queue.enqueue(start)
    while queue not empty do
        v <- queue.dequeue()
        if dist[v] = maxDist then continue
        for each w in adjacency[v] do
            if w not in dist then
                dist[w] <- dist[v] + 1
                output (w, dist[w]) ; queue.enqueue(w)
```

### 7.8 Edit distance (dynamic programming, two rows)

```
EDIT(a, b)
    prev[j] <- j for every j                         // row 0 of the table
    for i <- 1..|a| do
        curr[0] <- i
        for j <- 1..|b| do
            if a[i-1] = b[j-1] then curr[j] <- prev[j-1]
            else curr[j] <- 1 + min(prev[j], curr[j-1], prev[j-1])
        swap(prev, curr)
    return prev[|b|]                                 // 2 rows: O(|b|) space
```

`prefixDistanceWithin(a, b, limit)` uses the same loop with two changes: it reads the last row for the distance to every prefix of `b` at once, and it returns early when every value in a row is already above `limit`, because no later row can come back under it.

### 7.9 Undo (stack)

```
UNDO()
    if undoStack is empty then ERROR "nothing to undo"
    action <- undoStack.pop()
    case action.type of
        ADD:    remove the book from every index
        DELETE: re-insert the saved copy and its graph edges
        EDIT:   restore the saved title, author, category, year, copies
    if the undo is no longer possible then undoStack.push(action); ERROR
```

### 7.10 Saving and loading (journal)

```
AFTER EACH CHANGE
    append each new operation line to data/journal.txt         // O(1) per change

ON EXIT
    write the full snapshot (books, borrowers, transactions, cart, date)
    delete data/journal.txt

ON START
    load the snapshot
    for each line in data/journal.txt do
        call the matching Library method (ADDBOOK, EDIT, DELETE, UNDO,
        ADDBORROWER, BORROW, RETURN, RESHELVE, ADVANCE)
```

## 8. Complexity Analysis

Lookups by ISBN or ID take O(1). Adding and deleting books, title search and date-range search take O(log n). Only searching by part of an author's name, and re-sorting after a book changes, scale with the whole catalog.

Symbols: n = number of books, b = number of borrowers, T = number of transactions, h = one borrower's history length, k = number of results, m and q = string lengths, V and E = graph vertices and edges.

| Operation | Structure or algorithm | Time | Naive alternative |
|---|---|---|---|
| Find book by ISBN | Hash table | O(1) average | Linear scan, O(n) |
| Find borrower by ID | Hash table | O(1) average | Linear scan, O(b) |
| Add book | Hash table, AVL trees, array | O(log n) | - |
| Edit book | AVL delete and insert | O(log n) | - |
| Delete book | Hash table, AVL trees, swap with the last array slot | O(log n) | Shift the array, O(n) |
| Undo | Stack pop, then index updates | O(1) pop, plus the cost of the operation it reverses | - |
| List all books A to Z | AVL in-order traversal | O(n) | Sort each time, O(n log n) |
| List books in one category | Category index (hash table of AVL trees) | O(k) | Scan every book, O(n) |
| Show a sorted list again | Sort cache | O(n) to copy the saved list | Merge sort again, O(n log n) |
| Title prefix search | AVL prefix search | O(log n + k) | Check every title, O(n) |
| "Did you mean" suggestions | Edit distance (DP) | O(n × q × m) worst case, O(m) extra space; usually less with the early exit | Runs only when a search finds nothing |
| Author search | Author index (whole word); linear scan (part of a word) | O(1) lookup plus O(k) check; O(n) for part of a word | Scan every book, O(n) |
| Sort by author, year, category or availability | Merge sort | O(n log n), extra space O(n) | Bubble sort, O(n²) |
| Borrow | Active-loan hash table, list append, heap insert | O(log T), plus O(h) to add graph links | - |
| Return | Active-loan hash table, indexed heap removal, queue enqueue | O(log T) | Walk the history and search the heap, O(h + T) |
| Reshelve one book | Queue dequeue | O(1) | - |
| Overdue report | Heap read in order, no copy | O(k log k) | Check every loan then sort, O(T log T) |
| Records in a date range | Binary search on the log | O(log T + k) | Scan the whole log, O(T) |
| Borrower history | Linked-list traversal | O(h) | - |
| Recommendations | BFS on the graph | O(V + E) worst case | - |
| Save one change | Journal append | O(1) | Rewrite every file, O(n + T) |

**Space.** Each book is stored once and referenced by its indexes, so space is O(n). Each transaction is stored once and referenced by the log, the borrower's history and the heap, so space is O(T). The graph uses O(V + E).

## 9. Program Implementation

### 9.1 Development status

| Version | Status | Contents |
|---|---|---|
| v1.0 (this version) | Done | Console app with every core function: books, search, sorting, borrowers, borrowing, returns, reports, undo and saving. All 12 DSA topics and the optimizations in section 8. A test suite of 55 checks. |
| v2.0 | Planned | A Java Swing window on top of the same `Library` class, with tabs for books, borrowers, borrowing and returning, and reports. `Library` already exposes change counters (`getBookVersion()` and others) so the window can redraw only the tables whose data changed. |

Building the console version first lets every function be tested before any window code exists. Because the console only calls `Library` methods, the window in v2 will need no changes to the data structures.

### 9.2 Development environment

- **Language:** Java 17 (any JDK 17 or newer).
- **IDE:** Eclipse; the repository is an Eclipse project with run configurations in `eclipse-launch/`.
- **Libraries:** none beyond the standard JDK.

### 9.3 Program structure

| Package | Classes | Responsibility |
|---|---|---|
| `lms.ds` | `DynamicArray`, `HashTable`, `SinglyLinkedList`, `ArrayStack`, `LinkedQueue`, `MinHeap`, `AVLTree`, `Graph`, `MergeSort`, `BinarySearch`, `EditDistance` | The data structures and algorithms, written from scratch |
| `lms.model` | `Book`, `Borrower`, `Transaction` | The records: copy counts, active loans, due date and fine |
| `lms.core` | `Library`, `UndoAction`, `LibraryException`, `DataStore`, `SeedData` | Business rules, indexes, undo, saving and loading, demo data |
| `lms.app` | `Main` | The console menu: reads input, prints results, holds no rules |

```mermaid
flowchart TD
    M["Main (console menu)"] --> L["Library"]
    L --> H["HashTable: ISBN, ID, category, author, active loans"]
    L --> A["AVLTree: titles, categories"]
    L --> P["MinHeap: loans by due date"]
    L --> Q["LinkedQueue: reshelving cart"]
    L --> S["ArrayStack: undo"]
    L --> G["Graph: readers also borrowed"]
    L --> D["DynamicArray: catalog, transaction log"]
    L --> F["DataStore: snapshot + journal"]
```

### 9.4 Console menu

| Option | Main menu | Submenu |
|---|---|---|
| 1 | Books | Add, Edit, Delete, Undo last change |
| 2 | Search books | By title, By ISBN, By author |
| 3 | List books | All books sorted, Books in one category |
| 4 | Borrowers | Register, List, Details and history |
| 5 | Borrow a book | - |
| 6 | Return a book | - |
| 7 | Reshelve returned books | - |
| 8 | Reports | Overdue loans, Records by date, Readers also borrowed |
| 9 | Advance date (demo) | - |
| 0 | Exit | - |

The [user guide](USER_GUIDE.md) describes each option with example output.

### 9.5 Data storage

Data is kept in pipe-separated text files in the `data/` folder. At startup the program reads them once and loads everything into the data structures; all searching, sorting and reporting then works in memory. Each change is appended to `journal.txt` as one line, so nothing is lost if the program is closed suddenly. On exit, a full snapshot is written and the journal is emptied.

| File | Contents |
|---|---|
| `meta.txt` | The simulated date and the next transaction number |
| `books.txt` | One book per line: ISBN, title, author, category, year, total, available, in cart |
| `borrowers.txt` | One borrower per line: ID, name, contact |
| `transactions.txt` | One loan per line: ID, ISBN, borrower ID, borrow date, due date, return date, fine |
| `cart.txt` | ISBNs in the reshelving cart, front of the queue first |
| `journal.txt` | Changes since the last snapshot, for example `BORROW\|2023-00101\|9780451524935` |

On the first run, the program creates demo data: 20 books in 6 categories, 5 borrowers and about a month of loans, 2 of them overdue.

### 9.6 How to run

- **Windows:** `run.bat` (or `run.bat --fresh` for the demo data).
- **macOS / Linux:** `./run.sh` (or `./run.sh --fresh`).
- **Eclipse:** File > Import > General > Existing Projects into Workspace, select the repository folder, Finish. Then run "Library (console)" from `eclipse-launch/`.

### 9.7 Security and reliability

| Risk | What the program does |
|---|---|
| Huge or odd input (memory, slow searches, broken files) | Text is limited to 200 characters, ISBNs and IDs to 32 letters, digits and `-`, copies to 10,000, and the date jump to 3,650 days. Control characters and `\|` are refused. Search texts are cut to 200 characters. |
| Saved data lost when a file is damaged | The data folder is moved aside (`data-damaged-<time>`), never overwritten. `--fresh` also keeps the old data as `data-backup-<time>`. If it cannot be moved, the program stops instead. |
| Crash while saving | Snapshot files are written to `.tmp` files, flushed, then renamed (atomic); `meta.txt` last. Each journal write is flushed to disk. |
| Crash leaves an old journal beside a new snapshot | Each snapshot has a number and the journal starts with `SNAPSHOT\|number`. A journal from an older snapshot is ignored, so changes are not applied twice. |
| Program killed in the middle of a journal write | A last line without a newline is skipped and the user is told. |
| Hand-edited or damaged save | Every line is checked (field count, numbers, dates, the rules). After loading, copies on loan must match open loans, the cart must match the books, and no duplicates are allowed. The error names the file and line. |
| Personal data (borrower contacts) | The data folder and files are owner-only where the system supports it. Files are plain text and not encrypted, which is a limit of this version. |
| Language settings changing results | All case changes use `Locale.ROOT`, so a Turkish-language computer sorts and searches the same way. |

Speed changes: the hash table uses a power-of-two size with a bit mask and mixes the hash code first, and rehashing relinks entries instead of making new ones; the heap moves items into a gap instead of swapping them (half the position updates); merge sort skips halves that are already in order and copies only the left half; array removal and copying use one block copy. On 1,000,000 numbers merge sort went from about 1.0 s to 0.4 s, and removing from the front of a 100,000-element array 50,000 times went from about 27 s to under 1 s. The hash table and heap are about as fast as before; their change makes them safer against keys that cluster.

## 10. Testing and Results

`test/LibraryTests.java` runs 55 checks with no external libraries (`run-tests.bat` or `./run-tests.sh`). All 55 pass. Checks S1 to S16 cover safety and robustness (section 9.7).

### 10.1 Functional tests (demo data)

| # | Test | Expected result | Result |
|---|---|---|---|
| F1 | List A to Z | 20 books in title order | Pass |
| F2 | Sort by category | Titles A to Z inside each category (stable sort) | Pass |
| F3 | Title prefix "harry" | Both Harry Potter books | Pass |
| F4 | Typo "Harry Poter" | Both Harry Potter titles, 1 edit away | Pass |
| F5 | Typo "Algoritms" | Algorithms suggested | Pass |
| F6 | ISBN lookup 9780451524935 | 1984, 4 of 4 on the shelf | Pass |
| F7 | Author "orwell" and "orw" | 2 books each (index, then scan) | Pass |
| F8 | Category "Computing" | 5 books | Pass |
| F9 | Overdue report | Ana's 2 loans | Pass |
| F10 | Borrow while overdue | Refused | Pass |
| F11 | Borrow a second copy of the same book | Refused | Pass |
| F12 | Late return of Algorithms | PHP 20 fine; book in the cart | Pass |
| F13 | Reshelve 1 | El Filibusterismo first (oldest return) | Pass |
| F14 | Readers also borrowed, 1984 | Distance 1: Animal Farm, Introduction to Algorithms; distance 2: Algorithms, Clean Code | Pass |
| F15 | Records 20 to 10 days ago | Transactions 8 to 12 only | Pass |
| F16 | Add, then undo | Book removed again | Pass |
| F17 | Delete, then undo | Book restored | Pass |
| F18 | Register with blank contact | Contact shown as "-" | Pass |
| F19 | Advance 20 days | 6 overdue loans, earliest due first | Pass |
| F20 | Save, change, reload | Same library after reload | Pass |

### 10.2 Input validation

| # | Test | Result |
|---|---|---|
| V1 | Blank title | Refused with a message |
| V2 | Duplicate ISBN | Refused with a message |
| V3 | Year in the future | Refused with a message |
| V4 | Total copies below the number on loan | Refused with a message |
| V5 | Delete a book with copies on loan | Refused with a message |

The console also rejects numbers outside a menu range and badly formatted dates, and asks again. None of these stop the program.

### 10.3 Data structure checks

Each structure and optimization is compared with a slower, obviously correct version:

| # | Check | Result |
|---|---|---|
| D1 | Two-row edit distance vs the full DP table, 3,000 random pairs | Same answers |
| D2 | Early-exit prefix edit distance vs brute force, 4,000 random cases | Same answers |
| D3 | Heap read in order vs sorting all items | Same order; heap unchanged |
| D4 | Indexed heap: remove 200 of 400 items | Remaining items in heap order |
| D5 | Graph duplicate edges and vertex removal | 2 edges, then 0 |
| D6 | Category index vs full scan | Same books, same order |
| D7 | Category edit, then undo | Book moves, then moves back |
| D8 | Author edit | Author index follows it |
| D9 | Sort cache after adding a book | Re-sorted with the new book |
| D10 | Two deletes from the catalog | Every index still consistent |
| D11 | Return removes the loan from the heap | Overdue count drops at once |
| D12 | Returning the same book twice | Refused |
| D13 | Journal after 10 changes | 10 lines plus a one-line header |
| D14 | Snapshot plus journal replay | Exactly the same library |

### 10.4 Results

Version 1.0 meets every requirement in the project proposal and applies 12 DSA topics: arrays, hashing, linked lists, stacks, queues, heaps, trees, recursion, sorting, searching, graphs with BFS, and dynamic programming. Each one is matched to the operation it makes faster or simpler, and all 55 checks pass. The next step is version 2.0, the Swing window.
