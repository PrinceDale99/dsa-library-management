# User Guide

This guide covers every menu option of the console version (v1) and ends with a short demo script.

## Starting the program

| How | Command |
|---|---|
| Windows | `run.bat` (add `--fresh` to start from the demo data) |
| macOS / Linux | `./run.sh` (add `--fresh` to start from the demo data) |
| Eclipse | Run the configuration "Library (console)" or "Library (console, fresh demo data)" from `eclipse-launch/` |

On the first run, or with `--fresh`, the program creates demo data: 20 books in 6 categories, 5 borrowers and about a month of loans. Two of Ana Santos's loans are already overdue.

Type a number and press Enter. In a submenu, `0` goes back to the main menu.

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

## 1. Books

| Option | What it does |
|---|---|
| 1 > 1 Add book | Asks for ISBN, title, author, category, year and number of copies. |
| 1 > 2 Edit book | Asks for the ISBN, then each field. Press Enter to keep the current value. |
| 1 > 3 Delete book | Asks for the ISBN and a confirmation. A book with copies on loan or in the reshelving cart cannot be deleted. |
| 1 > 4 Undo last change | Reverses the most recent add, edit or delete. Press it again to go further back. |

Undo works on book changes only. Borrowing and returning are not undone; a mistaken loan is fixed by returning the book.

## 2. Search books

| Option | What it does |
|---|---|
| 2 > 1 By title | Lists every title that starts with what you type. If nothing matches, it suggests the closest titles. |
| 2 > 2 By ISBN | Shows one book's details and copy counts. |
| 2 > 3 By author | Lists books whose author contains what you type, such as `orwell` or `orw`. |

Example of a title with a typo:

```
Title (or the start of it): Harry Poter
  No title starts with "Harry Poter".
  Did you mean:
    - Harry Potter and the Sorcerer's Stone  (ISBN 9780439708180, 1 edit away)
    - Harry Potter and the Chamber of Secrets  (ISBN 9780439064873, 1 edit away)
```

## 3. List books

| Option | What it does |
|---|---|
| 3 > 1 All books, sorted | Choose title, author, year, category or most available. |
| 3 > 2 Books in one category | Shows the category names, then lists one category A to Z. |

In every book list, **Shelf** shows copies on the shelf out of the total, and **Cart** shows copies waiting to be reshelved.

## 4. Borrowers

| Option | What it does |
|---|---|
| 4 > 1 Register borrower | Asks for an ID (such as a student number), a name and an optional contact. |
| 4 > 2 List borrowers | All borrowers A to Z, with how many books each has out. |
| 4 > 3 Details and history | One borrower's full borrowing history, oldest first, with fines. |

## 5. Borrow a book

Asks for a borrower ID and an ISBN. The loan lasts 14 days. The borrow is refused when:

- no copy is on the shelf;
- the borrower already has 3 books;
- the borrower has an overdue book;
- the borrower already has a copy of the same book.

```
Borrower ID: 2023-00101
ISBN: 9780547928227
  ! Ana Santos has an overdue book. Return it first.
```

## 6. Return a book

Asks for a borrower ID and an ISBN. A late return shows the fine (PHP 5 per day late). The copy goes into the reshelving cart.

```
Borrower ID: 2023-00101
ISBN: 9780321573513
  Returned "Algorithms". It is now in the reshelving cart.
  Late by 4 day(s). Fine: PHP 20
```

## 7. Reshelve returned books

Shows the cart, front of the queue first, and asks how many books to put back. A copy can be borrowed again only after it is reshelved.

## 8. Reports

| Option | What it does |
|---|---|
| 8 > 1 Overdue loans | Every overdue loan, most overdue first, with days late and the fine so far. |
| 8 > 2 Borrowing records by date | Every loan that started between two dates (format YYYY-MM-DD). |
| 8 > 3 Readers also borrowed | For one book, the books its readers also borrowed: same reader first, then two steps away. |

```
Overdue loans, most overdue first:
  Title                          Borrower             Due          Days Fine so far
  Algorithms                     Ana Santos           2026-12-04      4   PHP 20
  Clean Code                     Ana Santos           2026-12-04      4   PHP 20
```

## 9. Advance date (demo)

Moves the simulated date forward by a number of days, so you can show loans becoming overdue and fines growing. The date is saved with the data.

## 0. Exit

Saves a full snapshot of the data and closes the program.

## Saving and your data

Everything is saved in the `data/` folder next to where the program runs:

| File | Contents |
|---|---|
| `meta.txt` | The simulated date and the next transaction number |
| `books.txt` | One book per line |
| `borrowers.txt` | One borrower per line |
| `transactions.txt` | One loan per line |
| `cart.txt` | The reshelving cart, front first |
| `journal.txt` | Changes since the last snapshot, one line each |

Each change is added to `journal.txt` immediately, so closing the window or stopping the program in Eclipse loses nothing. To start over, run with `--fresh` or delete the `data/` folder.

## Demo script (about 5 minutes)

Start with `--fresh` so the data matches these steps.

1. **2 > 1, type `harry`.** Both Harry Potter books appear, A to Z (AVL prefix search).
2. **2 > 1, type `Harry Poter`.** Nothing matches, so both titles are suggested, 1 edit away (dynamic programming).
3. **3 > 1, then 4 (category).** Titles stay A to Z inside each category (stable merge sort).
4. **8 > 1.** Ana Santos's two loans are overdue (heap).
5. **5, borrower `2023-00101`, ISBN `9780547928227`.** Refused because Ana has an overdue book.
6. **6, borrower `2023-00101`, ISBN `9780321573513`.** A PHP 20 fine, and the book goes into the cart.
7. **7, reshelve 1.** The oldest return goes back first (queue).
8. **8 > 3, ISBN `9780451524935` (1984).** Related books, closest first (graph and BFS).
9. **8 > 2, a date range of 20 to 10 days ago.** Only the loans in that range (binary search).
10. **1 > 1 add a book, 1 > 2 edit it, then 1 > 4 twice.** The edit is undone, then the add (stack).
11. **9, 20 days, then 8 > 1.** More loans are now overdue, still sorted by due date.

## Demo data reference

| Borrower ID | Name |
|---|---|
| 2023-00101 | Ana Santos |
| 2023-00102 | Ben Cruz |
| 2023-00103 | Carla Reyes |
| 2023-00104 | Dan Villanueva |
| 2023-00105 | Ella Mendoza |

| ISBN | Title |
|---|---|
| 9780451524935 | 1984 |
| 9780451526342 | Animal Farm |
| 9780321573513 | Algorithms |
| 9780132350884 | Clean Code |
| 9780262033848 | Introduction to Algorithms |
| 9780547928227 | The Hobbit |
| 9780439708180 | Harry Potter and the Sorcerer's Stone |
| 9780393354324 | Guns, Germs, and Steel |
