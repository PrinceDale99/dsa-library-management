# Library Management System: Project Documentation

DSA Final Project, Group 2. Version 1.0 (console).

1. [Introduction](#1-introduction)
2. [Problem Statement](#2-problem-statement)
3. [Objectives](#3-objectives)
4. [Scope and Limitations](#4-scope-and-limitations)
5. [Data Structures Used](#5-data-structures-used)
6. [Algorithms Used](#6-algorithms-used)
7. [Pseudocode and Flowcharts](#7-pseudocode) (flowcharts in 7.11)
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

### 7.11 Flowcharts

The flowcharts follow the real code in `Library` and `DataStore`. Red boxes are refusals: the program shows a message and **changes nothing** (every check runs before the first change). Green boxes are the steps that change data. The text after each box names the data structure used and its cost.

#### 7.11.1 Borrow a book (`Library.borrow`)

```mermaid
flowchart TD
    start([Start: borrower ID and ISBN]) --> b1{"Borrower exists?<br/>HashTable get, O(1)"}
    b1 -- No --> e1["Refuse: No borrower with that ID"]
    b1 -- Yes --> b2{"Book exists?<br/>HashTable get, O(1)"}
    b2 -- No --> e2["Refuse: No book with that ISBN"]
    b2 -- Yes --> b3{"At least 1 copy<br/>on the shelf?"}
    b3 -- No --> e3["Refuse: no copy on the shelf"]
    b3 -- Yes --> b4{"Borrower has fewer<br/>than 3 active loans?"}
    b4 -- No --> e4["Refuse: limit of 3 books"]
    b4 -- Yes --> b5{"Any active loan overdue?<br/>checks at most 3 loans"}
    b5 -- Yes --> e5["Refuse: return the overdue book first"]
    b5 -- No --> b6{"Already holds a copy<br/>of this book?<br/>HashTable get, O(1)"}
    b6 -- Yes --> e6["Refuse: already has this book"]
    b6 -- No --> s1["Create the loan:<br/>due date = today + 14 days"]
    s1 --> s2["Graph: link this book to every book<br/>in the borrower's history, O(history)"]
    s2 --> s3["Append to the transaction log<br/>DynamicArray, O(1)"]
    s3 --> s4["Append to the borrower's history<br/>linked list tail, O(1)"]
    s4 --> s5["Add to the borrower's active loans<br/>HashTable put, O(1)"]
    s5 --> s6["Insert into the due-date heap<br/>MinHeap, O(log n)"]
    s6 --> s7["Shelf copies of the book minus 1"]
    s7 --> s8["Append BORROW line to the journal"]
    s8 --> done([Done: show the due date])

    classDef refuse fill:#fde2e2,stroke:#c0392b,color:#000
    classDef change fill:#e2f5e3,stroke:#2e8b3d,color:#000
    class e1,e2,e3,e4,e5,e6 refuse
    class s1,s2,s3,s4,s5,s6,s7,s8 change
```

#### 7.11.2 Return a book and reshelve it (`Library.returnBook`, `Library.reshelve`)

```mermaid
flowchart TD
    start([Start: borrower ID and ISBN]) --> r1{"Borrower exists?"}
    r1 -- No --> e1["Refuse: No borrower with that ID"]
    r1 -- Yes --> r2{"Borrower has an active loan<br/>for this ISBN?<br/>HashTable get, O(1)"}
    r2 -- No --> e2["Refuse: no active loan for this ISBN"]
    r2 -- Yes --> r3["Mark the loan returned today"]
    r3 --> r4{"Returned after<br/>the due date?"}
    r4 -- Yes --> r5["Fine = days late x PHP 5"]
    r4 -- No --> r6["Fine = 0"]
    r5 --> r7
    r6 --> r7["Remove from the borrower's active loans<br/>HashTable remove, O(1)"]
    r7 --> r8["Remove from the due-date heap<br/>indexed MinHeap, O(log n)"]
    r8 --> r9["Book: copy goes to 'in reshelving' count<br/>not yet on the shelf"]
    r9 --> r10["Enqueue the book in the reshelving cart<br/>LinkedQueue, O(1)"]
    r10 --> r11["Append RETURN line to the journal"]
    r11 --> wait([Book waits in the cart])
    wait --> h1["Staff choose how many to reshelve"]
    h1 --> h2{"Cart empty or<br/>count reached?"}
    h2 -- No --> h3["Dequeue the oldest book<br/>first returned, first reshelved"]
    h3 --> h4["Move one copy from the cart to the shelf"]
    h4 --> h2
    h2 -- Yes --> h5["Append RESHELVE line to the journal"]
    h5 --> done([Done])

    classDef refuse fill:#fde2e2,stroke:#c0392b,color:#000
    classDef change fill:#e2f5e3,stroke:#2e8b3d,color:#000
    class e1,e2 refuse
    class r3,r5,r6,r7,r8,r9,r10,r11,h3,h4,h5 change
```

#### 7.11.3 Search by title with "Did you mean...?" (`searchByTitle`, `suggestTitles`)

```mermaid
flowchart TD
    start([Start: text typed by the user]) --> t1["Trim, cut to 200 characters, make lower case"]
    t1 --> t2{"Text empty?"}
    t2 -- Yes --> t3["Return every book A to Z<br/>AVL in-order walk, O(n)"]
    t2 -- No --> t4["AVL prefix search:<br/>titles that start with the text<br/>O(log n + k)"]
    t4 --> t5{"Any match?"}
    t5 -- Yes --> t6([Show the matching books A to Z])
    t5 -- No --> t7["Tolerance = max of 1 and length / 4"]
    t7 --> t8["For each title: edit distance between the text<br/>and the title's start<br/>DP with 2 rows, stops early when too far"]
    t8 --> t9{"Distance within<br/>the tolerance?"}
    t9 -- Yes --> t10["Keep as a suggestion"]
    t9 -- No --> t11["Skip the title"]
    t10 --> t12{"More titles?"}
    t11 --> t12
    t12 -- Yes --> t8
    t12 -- No --> t13["Merge sort suggestions by distance<br/>stable, O(k log k)"]
    t13 --> t14([Show the closest 3 as Did you mean])
    t3 --> t6
```

#### 7.11.4 Search by author (`Library.searchByAuthor`)

```mermaid
flowchart TD
    start([Start: text typed by the user]) --> a1["Trim, cut to 200 characters, make lower case"]
    a1 --> a2{"Text empty?"}
    a2 -- Yes --> a3([Return nothing])
    a2 -- No --> a4["Split the text into words"]
    a4 --> a5["Look up each word in the author index<br/>HashTable, O(1) per word"]
    a5 --> a6{"Any word found?"}
    a6 -- Yes --> a7["Take the shortest matching list as candidates"]
    a7 --> a8["Keep candidates whose author contains the text"]
    a6 -- No --> a9
    a8 --> a10{"Any book kept?"}
    a10 -- Yes --> a11
    a10 -- No --> a9["Fallback: check every book's author<br/>linear scan, O(n)<br/>handles part of a word, like orw"]
    a9 --> a11["Merge sort the result by title"]
    a11 --> a12([Show the books])
```

#### 7.11.5 Add, edit, delete and undo books (`Library` book operations)

```mermaid
flowchart TD
    start([Choose a book action]) --> k1{"Which action?"}

    k1 -- Add --> a1{"Fields valid?<br/>not blank, length, no pipe or control<br/>characters, year, copies 1 to 10,000"}
    a1 -- No --> ea["Refuse with a message"]
    a1 -- Yes --> a2{"ISBN already used?<br/>HashTable, O(1)"}
    a2 -- Yes --> ea
    a2 -- No --> a3["Insert into every index:<br/>ISBN hash, title AVL, category AVL,<br/>author index, catalog array, graph"]
    a3 --> a4["Push ADD on the undo stack"]

    k1 -- Edit --> d1{"Book exists and new values valid?<br/>total copies at least the copies out"}
    d1 -- No --> ea
    d1 -- Yes --> d2["Remove from the title, category<br/>and author indexes"]
    d2 --> d3["Change the fields"]
    d3 --> d4["Put back into the indexes"]
    d4 --> d5["Push EDIT with the old values<br/>on the undo stack"]

    k1 -- Delete --> x1{"Book exists with no copies<br/>on loan or in the cart?"}
    x1 -- No --> ea
    x1 -- Yes --> x2["Remove from every index,<br/>remember its graph neighbours"]
    x2 --> x3["Push DELETE with a copy<br/>on the undo stack"]

    k1 -- Undo --> u1{"Undo stack empty?"}
    u1 -- Yes --> ea
    u1 -- No --> u2["Pop the most recent action<br/>stack: last in, first out"]
    u2 --> u3{"Still safe to undo?<br/>no copies out, ISBN not reused"}
    u3 -- No --> u4["Put the action back and refuse"]
    u3 -- Yes --> u5["Reverse it: remove the added book,<br/>restore the deleted book,<br/>or restore the old values"]

    a4 --> j["Append the change to the journal"]
    d5 --> j
    x3 --> j
    u5 --> j
    j --> done([Done])

    classDef refuse fill:#fde2e2,stroke:#c0392b,color:#000
    class ea,u4 refuse
```

#### 7.11.6 Overdue report and "readers also borrowed" (`overdueLoans`, `recommendations`)

```mermaid
flowchart TD
    subgraph Overdue["Overdue report"]
        o1([Start]) --> o2["Start at the top of the due-date heap"]
        o2 --> o3["Take the loan with the earliest due date<br/>not yet read<br/>small helper heap, O(log k)"]
        o3 --> o4{"Due date before today?"}
        o4 -- Yes --> o5["Add to the report,<br/>queue its two children"]
        o5 --> o6{"Anything left to read?"}
        o6 -- Yes --> o3
        o6 -- No --> o7
        o4 -- No --> o7(["Stop: every later loan is due later.<br/>Show the report, most overdue first"])
    end

    subgraph Recs["Readers also borrowed (BFS)"]
        g1([Start: ISBN]) --> g2["Distance of the start book = 0<br/>put it in the queue"]
        g2 --> g3{"Queue empty?"}
        g3 -- Yes --> g8(["Show the books found, nearest first"])
        g3 -- No --> g4["Take the first book from the queue"]
        g4 --> g5{"Its distance is 2<br/>or more?"}
        g5 -- Yes --> g3
        g5 -- No --> g6["For each neighbour not seen yet:<br/>distance + 1, add to the result and the queue"]
        g6 --> g3
    end
```

#### 7.11.7 Starting the program, loading and saving (`Main`, `DataStore`)

```mermaid
flowchart TD
    start([Program starts]) --> p1{"Saved data exists<br/>in the data folder?"}
    p1 -- No --> seed
    p1 -- Yes --> p2{"Started with --fresh?"}
    p2 -- Yes --> p3["Move the old folder aside as<br/>data-backup-time<br/>never delete it"]
    p3 --> p3b{"Moved?"}
    p3b -- No --> halt([Stop: nothing was changed])
    p3b -- Yes --> seed
    p2 -- No --> l1["Read meta, books, borrowers,<br/>transactions and cart files<br/>every line checked"]
    l1 --> l2{"All lines valid?"}
    l2 -- No --> bad
    l2 -- Yes --> l3{"Totals agree?<br/>copies out = open loans,<br/>cart = cart counts, no duplicates"}
    l3 -- No --> bad
    l3 -- Yes --> l4{"Journal present?"}
    l4 -- No --> ready
    l4 -- Yes --> l5{"Journal's snapshot number<br/>equals the snapshot's?"}
    l5 -- No --> l6["Ignore the old journal<br/>already inside the snapshot"]
    l6 --> ready
    l5 -- Yes --> l7["Drop a half-written last line<br/>no newline at the end"]
    l7 --> l8["Replay each line through the normal<br/>Library methods"]
    l8 --> l9{"Every line accepted?"}
    l9 -- No --> bad
    l9 -- Yes --> ready
    bad["Move the folder aside as<br/>data-damaged-time and tell the user"] --> seed
    seed["Create the demo data<br/>and save a first snapshot"] --> ready
    ready(["Show the main menu"]) --> m1["User does an action"]
    m1 --> m2["Append the change to journal.txt<br/>and flush it to disk, O(1)"]
    m2 --> m3{"Exit?"}
    m3 -- No --> m1
    m3 -- Yes --> m4["Write every file to a .tmp file<br/>and flush it"]
    m4 --> m5["Rename the .tmp files into place<br/>meta.txt last, new snapshot number"]
    m5 --> m6["Delete the journal"]
    m6 --> end1([Goodbye])

    classDef refuse fill:#fde2e2,stroke:#c0392b,color:#000
    class halt,bad refuse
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
