# Changelog

## v2.0 (planned)

- Java Swing window on top of the same `Library` class: tabs for books, borrowers, borrowing and returning, and reports.
- The window will redraw only the tables whose data changed, using the change counters `Library` already exposes.

## v1.1: security and speed

- Saved data is never overwritten when it cannot be read or when `--fresh` is used: the old folder is moved aside first.
- Crash-safe saving: temporary files and atomic rename, snapshot numbers so an old journal is not applied twice, flushed journal writes, and a half-written last journal line is skipped.
- Loading checks every line and the totals (loans, cart, copy counts) and names the file and line when something is wrong.
- Input limits: text length, ISBN and ID characters, copies and date jump; control characters refused.
- Author search no longer misses a match when the word index finds nothing, and accented letters count as letters.
- Case changes use `Locale.ROOT`.
- Faster: merge sort (about 2.4x on 1,000,000 numbers), array remove and copy (block copy), heap sifting, hash table rehashing.
- 16 new checks (55 in total).
- Clearer variable names throughout the source.
- Seven detailed flowcharts in the documentation (section 7.11): borrow, return and reshelve, title search with suggestions, author search, book changes and undo, reports, and start-up with loading and saving.

## v1.0

The console version, with every core feature.

### Features

- Add, edit and delete books, with undo.
- Search by ISBN, by title prefix and by author; "Did you mean...?" suggestions for titles with typos.
- Sort the catalog by title, author, year, category or availability; list one category.
- Register borrowers and view each one's borrowing history.
- Borrow and return with 14-day loans, a 3-book limit, an overdue block and PHP 5/day fines.
- Reshelving cart: returned copies become available after they are reshelved, first returned first.
- Reports: overdue loans, borrowing records by date range, "readers also borrowed".
- Simulated date for demonstrating due dates and fines.
- Demo data on first run.

### Data structures and algorithms

- 11 hand-written classes in `lms.ds`: `DynamicArray`, `HashTable`, `SinglyLinkedList`, `ArrayStack`, `LinkedQueue`, `MinHeap`, `AVLTree`, `Graph`, `MergeSort`, `BinarySearch`, `EditDistance`.
- 12 DSA topics: arrays, hashing, linked lists, stacks, queues, heaps, trees, recursion, sorting, searching, graphs with BFS, dynamic programming.

### Optimizations

- Overdue report reads the heap in order without copying it: O(k log k) for k overdue loans.
- Indexed heap: a returned loan is removed at once in O(log n).
- Each borrower keeps a hash table of active loans, so borrow and return checks are O(1).
- Category index (a hash table of AVL trees) and author-word index.
- Edit distance keeps two rows of the DP table and stops early when a title is too far away.
- Deleting a book swaps the last catalog entry into its slot instead of shifting the array.
- Graph neighbours are kept in hash sets, so duplicate edges are checked in O(1).
- Sorted lists are cached until a book changes.
- Saving appends one journal line per change instead of rewriting every file.

### Tests

- `test/LibraryTests.java`: 20 functional tests, 5 input validation tests and 14 data structure checks. All pass.
