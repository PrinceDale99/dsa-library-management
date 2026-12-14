package lms.app;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

import lms.core.DataStore;
import lms.core.Library;
import lms.core.LibraryException;
import lms.core.SeedData;
import lms.ds.DynamicArray;
import lms.ds.Graph;
import lms.model.Book;
import lms.model.Borrower;
import lms.model.Transaction;

/**
 * Console menu for the Library Management System.
 * This class only reads input and prints output; all logic is in Library.
 *
 * Run:  java -cp out lms.app.Main            (loads ./data, or creates demo data)
 *       java -cp out lms.app.Main --fresh    (ignores saved data, starts from demo data)
 */
public class Main {

    private static final Path DATA_DIR = Path.of("data");
    private static final int MAX_INPUT = Library.MAX_TEXT + 1; // one over the limit, so Library can still report "too long"

    private final Scanner in = new Scanner(System.in);
    private Library lib;

    public static void main(String[] args) {
        new Main().run(args.length > 0 && args[0].equals("--fresh"));
    }

    private void run(boolean fresh) {
        lib = loadOrSeed(fresh);
        while (true) {
            printMenu();
            String choice = readLine("Choose: ");
            if (choice.equals("0")) {
                save();
                System.out.println("Goodbye!");
                return;
            }
            try {
                handle(choice);
            } catch (LibraryException e) {
                System.out.println("  ! " + e.getMessage());
            }
            if (lib.hasUnsavedChanges()) {
                journal(); // append just the change (one line), so nothing is lost if the program is stopped
            }
        }
    }

    private Library loadOrSeed(boolean fresh) {
        try {
            if (DataStore.exists(DATA_DIR)) {
                if (!fresh) {
                    try {
                        Library loaded = DataStore.load(DATA_DIR);
                        String note = DataStore.takeWarning();
                        if (note != null) System.out.println("  Note: " + note);
                        return loaded;
                    } catch (IOException | RuntimeException e) {
                        System.out.println("Could not read saved data. " + e.getMessage());
                        Path kept = DataStore.backup(DATA_DIR, "damaged");
                        System.out.println("Your files were kept in " + kept + " and nothing was overwritten.");
                        System.out.println("Starting with demo data.");
                    }
                } else {
                    Path kept = DataStore.backup(DATA_DIR, "backup");
                    System.out.println("Existing data was kept in " + kept + ".");
                }
            }
        } catch (IOException e) {
            // Never overwrite saved data we could not set aside.
            System.out.println("  ! Could not set the saved data aside (" + e.getMessage() + "). Nothing was changed. Exiting.");
            System.exit(1);
        }
        Library seeded = SeedData.create(LocalDate.now());
        try {
            DataStore.save(seeded, DATA_DIR); // start the files from a full snapshot of the demo data
        } catch (IOException e) {
            System.out.println("  ! Could not save: " + e.getMessage());
        }
        return seeded;
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== LIBRARY MANAGEMENT SYSTEM ===   Today: " + lib.getToday());
        System.out.println(" 1. Books (add, edit, delete, undo)");
        System.out.println(" 2. Search books");
        System.out.println(" 3. List books");
        System.out.println(" 4. Borrowers");
        System.out.println(" 5. Borrow a book");
        System.out.println(" 6. Return a book");
        System.out.println(" 7. Reshelve returned books");
        System.out.println(" 8. Reports");
        System.out.println(" 9. Advance date (demo)");
        System.out.println(" 0. Exit");
    }

    private void handle(String choice) {
        switch (choice) {
            case "1" -> {
                switch (submenu("Add book", "Edit book", "Delete book", "Undo last change")) {
                    case 1 -> addBook();
                    case 2 -> editBook();
                    case 3 -> deleteBook();
                    case 4 -> System.out.println("  " + lib.undo());
                    default -> { }
                }
            }
            case "2" -> {
                switch (submenu("By title", "By ISBN", "By author")) {
                    case 1 -> searchTitle();
                    case 2 -> searchIsbn();
                    case 3 -> printBooks(lib.searchByAuthor(readLine("Author name (or part of it): ")));
                    default -> { }
                }
            }
            case "3" -> {
                switch (submenu("All books, sorted", "Books in one category")) {
                    case 1 -> listSorted();
                    case 2 -> listCategory();
                    default -> { }
                }
            }
            case "4" -> {
                switch (submenu("Register borrower", "List borrowers", "Borrower details and history")) {
                    case 1 -> addBorrower();
                    case 2 -> listBorrowers();
                    case 3 -> borrowerDetails();
                    default -> { }
                }
            }
            case "5" -> borrow();
            case "6" -> returnBook();
            case "7" -> reshelvingCart();
            case "8" -> {
                switch (submenu("Overdue loans", "Borrowing records by date", "Readers also borrowed")) {
                    case 1 -> overdueReport();
                    case 2 -> recordsByDate();
                    case 3 -> recommendations();
                    default -> { }
                }
            }
            case "9" -> {
                lib.advanceDays(readInt("Move the date forward by how many days? ", 1, 365));
                System.out.println("  Today is now " + lib.getToday());
            }
            default -> System.out.println("  ! Unknown option.");
        }
    }

    /** Prints numbered options plus "0. Back" and returns the choice (0 = back). */
    private int submenu(String... options) {
        for (int i = 0; i < options.length; i++) {
            System.out.println("   " + (i + 1) + ". " + options[i]);
        }
        System.out.println("   0. Back");
        return readInt("  Choose: ", 0, options.length);
    }

    // ------------------------------------------------------------------ books

    private void addBook() {
        String isbn = readLine("ISBN: ");
        String title = readLine("Title: ");
        String author = readLine("Author: ");
        String category = readLine("Category: ");
        int year = readInt("Year published: ", 1000, lib.getToday().getYear());
        int copies = readInt("Number of copies: ", 1, 1000);
        Book b = lib.addBook(isbn, title, author, category, year, copies);
        System.out.println("  Added \"" + b.getTitle() + "\".");
    }

    private void editBook() {
        Book b = lib.findByIsbn(readLine("ISBN of the book to edit: "));
        if (b == null) {
            System.out.println("  ! Book not found.");
            return;
        }
        System.out.println("  Press Enter to keep the current value.");
        String title = readOptional("Title [" + b.getTitle() + "]: ");
        String author = readOptional("Author [" + b.getAuthor() + "]: ");
        String category = readOptional("Category [" + b.getCategory() + "]: ");
        String year = readOptional("Year [" + b.getYear() + "]: ");
        String total = readOptional("Total copies [" + b.getTotalCopies() + "]: ");
        lib.editBook(b.getIsbn(), title, author, category,
                year == null ? -1 : parseIntOr(year, -2),
                total == null ? -1 : parseIntOr(total, -2));
        System.out.println("  Saved changes.");
    }

    private void deleteBook() {
        Book b = lib.findByIsbn(readLine("ISBN of the book to delete: "));
        if (b == null) {
            System.out.println("  ! Book not found.");
            return;
        }
        if (readLine("Delete \"" + b.getTitle() + "\"? (y/n): ").equalsIgnoreCase("y")) {
            lib.deleteBook(b.getIsbn());
            System.out.println("  Deleted.");
        }
    }

    private void searchIsbn() {
        Book b = lib.findByIsbn(readLine("ISBN: "));
        if (b == null) {
            System.out.println("  No book with that ISBN.");
        } else {
            printBookDetail(b);
        }
    }

    private void searchTitle() {
        String q = readLine("Title (or the start of it): ");
        DynamicArray<Book> found = lib.searchByTitle(q);
        if (!found.isEmpty()) {
            printBooks(found);
            return;
        }
        System.out.println("  No title starts with \"" + q + "\".");
        DynamicArray<Library.Suggestion> s = lib.suggestTitles(q, 3);
        if (!s.isEmpty()) {
            System.out.println("  Did you mean:");
            for (Library.Suggestion sg : s) {
                System.out.printf("    - %s  (ISBN %s, %d edit%s away)%n", sg.book().getTitle(),
                        sg.book().getIsbn(), sg.distance(), sg.distance() == 1 ? "" : "s");
            }
        }
    }

    private void listSorted() {
        System.out.println("  Sort by: 1) Title  2) Author  3) Year  4) Category  5) Most available");
        int c = readInt("  Choose: ", 1, 5);
        Library.SortField f = Library.SortField.values()[c - 1];
        printBooks(lib.sortedCatalog(f));
    }

    private void listCategory() {
        DynamicArray<String> cats = lib.categories();
        System.out.print("  Categories: ");
        for (int i = 0; i < cats.size(); i++) {
            System.out.print((i > 0 ? ", " : "") + cats.get(i));
        }
        System.out.println();
        printBooks(lib.booksInCategory(readLine("Category: ")));
    }

    // -------------------------------------------------------------- borrowers

    private void addBorrower() {
        String id = readLine("Borrower ID (e.g. student number): ");
        String name = readLine("Full name: ");
        String contact = readLine("Contact (email/phone, optional): ");
        Borrower b = lib.addBorrower(id, name, contact);
        System.out.println("  Registered " + b.getName() + ".");
    }

    private void listBorrowers() {
        DynamicArray<Borrower> list = lib.borrowersByName();
        if (list.isEmpty()) {
            System.out.println("  No borrowers yet.");
            return;
        }
        System.out.printf("  %-12s %-22s %-26s %s%n", "ID", "Name", "Contact", "Books out");
        for (Borrower b : list) {
            System.out.printf("  %-12s %-22s %-26s %d/%d%n", b.getId(), cut(b.getName(), 22),
                    cut(b.getContact(), 26), b.getActiveLoans(), Borrower.MAX_ACTIVE_LOANS);
        }
    }

    private void borrowerDetails() {
        Borrower b = lib.findBorrower(readLine("Borrower ID: "));
        if (b == null) {
            System.out.println("  ! Borrower not found.");
            return;
        }
        System.out.println("  " + b.getName() + " (" + b.getId() + "), " + b.getContact());
        System.out.println("  Books out: " + b.getActiveLoans() + "/" + Borrower.MAX_ACTIVE_LOANS);
        System.out.println("  Borrowing history (oldest first):");
        if (b.getHistory().isEmpty()) {
            System.out.println("    (none)");
            return;
        }
        printTransactions(b.getHistory());
    }

    // ----------------------------------------------------------- transactions

    private void borrow() {
        String id = readLine("Borrower ID: ");
        String isbn = readLine("ISBN: ");
        Transaction t = lib.borrow(id, isbn);
        System.out.println("  Borrowed \"" + titleOf(t.getIsbn()) + "\". Due on " + t.getDueDate() + ".");
    }

    private void returnBook() {
        String id = readLine("Borrower ID: ");
        String isbn = readLine("ISBN: ");
        Transaction t = lib.returnBook(id, isbn);
        System.out.println("  Returned \"" + titleOf(t.getIsbn()) + "\". It is now in the reshelving cart.");
        if (t.getFine() > 0) {
            System.out.println("  Late by " + t.daysLate(t.getReturnDate()) + " day(s). Fine: PHP " + t.getFine());
        }
    }

    private void reshelvingCart() {
        DynamicArray<Book> cart = lib.cartContents();
        if (cart.isEmpty()) {
            System.out.println("  The reshelving cart is empty.");
            return;
        }
        System.out.println("  Cart (front of the queue first):");
        int i = 1;
        for (Book b : cart) {
            System.out.printf("   %2d. %s  [%s]%n", i++, b.getTitle(), b.getCategory());
        }
        int n = readInt("How many books to reshelve now? (0 = none) ", 0, cart.size());
        for (Book b : lib.reshelve(n)) {
            System.out.println("  Reshelved \"" + b.getTitle() + "\" (" + b.getAvailableCopies() + " now on the shelf)");
        }
    }

    private void overdueReport() {
        DynamicArray<Transaction> list = lib.overdueLoans();
        if (list.isEmpty()) {
            System.out.println("  No overdue books.");
            return;
        }
        System.out.println("  Overdue loans, most overdue first:");
        System.out.printf("  %-30s %-20s %-11s %5s %8s%n", "Title", "Borrower", "Due", "Days", "Fine so far");
        for (Transaction t : list) {
            long late = t.daysLate(lib.getToday());
            Borrower b = lib.findBorrower(t.getBorrowerId());
            System.out.printf("  %-30s %-20s %-11s %5d %8s%n", cut(titleOf(t.getIsbn()), 30),
                    cut(b == null ? t.getBorrowerId() : b.getName(), 20), t.getDueDate(), late,
                    "PHP " + late * Transaction.FINE_PER_DAY);
        }
    }

    private void recordsByDate() {
        LocalDate from = readDate("From date (YYYY-MM-DD): ");
        LocalDate to = readDate("To date (YYYY-MM-DD): ");
        if (to.isBefore(from)) {
            System.out.println("  ! 'To' date is before 'From' date.");
            return;
        }
        DynamicArray<Transaction> list = lib.transactionsBetween(from, to);
        if (list.isEmpty()) {
            System.out.println("  No borrowing records in that range.");
            return;
        }
        printTransactions(list);
    }

    private void recommendations() {
        Book b = lib.findByIsbn(readLine("ISBN of a book: "));
        if (b == null) {
            System.out.println("  ! Book not found.");
            return;
        }
        DynamicArray<Graph.Visit<String>> visits = lib.recommendations(b.getIsbn());
        if (visits.isEmpty()) {
            System.out.println("  No one who borrowed \"" + b.getTitle() + "\" has borrowed other books yet.");
            return;
        }
        System.out.println("  Readers of \"" + b.getTitle() + "\" also borrowed (closest first):");
        for (Graph.Visit<String> v : visits) {
            String how = v.distance() == 1 ? "same reader" : "2 steps away";
            System.out.println("    - " + titleOf(v.vertex()) + "  (" + how + ")");
        }
    }

    // ---------------------------------------------------------------- output

    private void printBooks(DynamicArray<Book> books) {
        if (books.isEmpty()) {
            System.out.println("  No books found.");
            return;
        }
        System.out.printf("  %-14s %-34s %-20s %-12s %4s %6s %4s%n",
                "ISBN", "Title", "Author", "Category", "Year", "Shelf", "Cart");
        for (Book b : books) {
            System.out.printf("  %-14s %-34s %-20s %-12s %4d %6s %4d%n", b.getIsbn(), cut(b.getTitle(), 34),
                    cut(b.getAuthor(), 20), cut(b.getCategory(), 12), b.getYear(),
                    b.getAvailableCopies() + "/" + b.getTotalCopies(), b.getInReshelving());
        }
        System.out.println("  (" + books.size() + " book" + (books.size() == 1 ? "" : "s") + ")");
    }

    private void printBookDetail(Book b) {
        System.out.println("  ISBN:      " + b.getIsbn());
        System.out.println("  Title:     " + b.getTitle());
        System.out.println("  Author:    " + b.getAuthor());
        System.out.println("  Category:  " + b.getCategory());
        System.out.println("  Year:      " + b.getYear());
        System.out.println("  Copies:    " + b.getTotalCopies() + " total, " + b.getAvailableCopies()
                + " on shelf, " + b.onLoan() + " on loan, " + b.getInReshelving() + " in reshelving cart");
    }

    private void printTransactions(Iterable<Transaction> list) {
        System.out.printf("  %-4s %-28s %-12s %-11s %-11s %-11s %s%n",
                "#", "Title", "Borrower", "Borrowed", "Due", "Returned", "Fine");
        for (Transaction t : list) {
            String status = t.getReturnDate() != null ? t.getReturnDate().toString()
                    : (t.isOverdue(lib.getToday()) ? "OVERDUE" : "on loan");
            System.out.printf("  %-4d %-28s %-12s %-11s %-11s %-11s %s%n", t.getId(), cut(titleOf(t.getIsbn()), 28),
                    t.getBorrowerId(), t.getBorrowDate(), t.getDueDate(), status,
                    t.getFine() > 0 ? "PHP " + t.getFine() : "-");
        }
    }

    private String titleOf(String isbn) {
        Book b = lib.findByIsbn(isbn);
        return b == null ? "(deleted book " + isbn + ")" : b.getTitle();
    }

    private static String cut(String s, int width) {
        return s.length() <= width ? s : s.substring(0, width - 1) + "~";
    }

    // ----------------------------------------------------------------- input

    /** Appends the latest change(s) to the journal file. */
    private void journal() {
        try {
            DataStore.appendJournal(lib, DATA_DIR);
        } catch (IOException e) {
            System.out.println("  ! Could not save: " + e.getMessage());
        }
    }

    /** Writes a full snapshot (on exit); this also empties the journal. */
    private void save() {
        try {
            DataStore.save(lib, DATA_DIR);
        } catch (IOException e) {
            System.out.println("  ! Could not save: " + e.getMessage());
        }
    }

    /** Reads a line; returns "0" at end of input so the program exits cleanly. */
    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return "0";
        String line = in.nextLine().trim();
        if (line.length() > MAX_INPUT) { // a huge paste: keep it small (Library refuses over-long fields anyway)
            System.out.println("  ! Input too long; only the first " + MAX_INPUT + " characters were kept.");
            line = line.substring(0, MAX_INPUT);
        }
        return line;
    }

    /** Returns null when the user just presses Enter. */
    private String readOptional(String prompt) {
        String s = readLine(prompt);
        return s.isEmpty() ? null : s;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt);
            int v = parseIntOr(s, Integer.MIN_VALUE);
            if (v >= min && v <= max) return v;
            System.out.println("  ! Enter a whole number from " + min + " to " + max + ".");
            if (!in.hasNextLine()) return min;
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("  ! Use the format YYYY-MM-DD, e.g. " + lib.getToday());
                if (!in.hasNextLine()) return lib.getToday();
            }
        }
    }

    private static int parseIntOr(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
