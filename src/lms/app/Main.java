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

    private final Scanner keyboard = new Scanner(System.in);
    private Library library;

    public static void main(String[] args) {
        new Main().run(args.length > 0 && args[0].equals("--fresh"));
    }

    private void run(boolean fresh) {
        library = loadOrSeed(fresh);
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
            } catch (LibraryException problem) {
                System.out.println("  ! " + problem.getMessage());
            }
            if (library.hasUnsavedChanges()) {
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
                    } catch (IOException | RuntimeException problem) {
                        System.out.println("Could not read saved data. " + problem.getMessage());
                        Path kept = DataStore.backup(DATA_DIR, "damaged");
                        System.out.println("Your files were kept in " + kept + " and nothing was overwritten.");
                        System.out.println("Starting with demo data.");
                    }
                } else {
                    Path kept = DataStore.backup(DATA_DIR, "backup");
                    System.out.println("Existing data was kept in " + kept + ".");
                }
            }
        } catch (IOException problem) {
            // Never overwrite saved data we could not set aside.
            System.out.println("  ! Could not set the saved data aside (" + problem.getMessage() + "). Nothing was changed. Exiting.");
            System.exit(1);
        }
        Library seeded = SeedData.create(LocalDate.now());
        try {
            DataStore.save(seeded, DATA_DIR); // start the files from a full snapshot of the demo data
        } catch (IOException problem) {
            System.out.println("  ! Could not save: " + problem.getMessage());
        }
        return seeded;
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== LIBRARY MANAGEMENT SYSTEM ===   Today: " + library.getToday());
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
                    case 4 -> System.out.println("  " + library.undo());
                    default -> { }
                }
            }
            case "2" -> {
                switch (submenu("By title", "By ISBN", "By author")) {
                    case 1 -> searchTitle();
                    case 2 -> searchIsbn();
                    case 3 -> printBooks(library.searchByAuthor(readLine("Author name (or part of it): ")));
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
                library.advanceDays(readInt("Move the date forward by how many days? ", 1, 365));
                System.out.println("  Today is now " + library.getToday());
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
        int year = readInt("Year published: ", 1000, library.getToday().getYear());
        int copies = readInt("Number of copies: ", 1, 1000);
        Book book = library.addBook(isbn, title, author, category, year, copies);
        System.out.println("  Added \"" + book.getTitle() + "\".");
    }

    private void editBook() {
        Book book = library.findByIsbn(readLine("ISBN of the book to edit: "));
        if (book == null) {
            System.out.println("  ! Book not found.");
            return;
        }
        System.out.println("  Press Enter to keep the current value.");
        String title = readOptional("Title [" + book.getTitle() + "]: ");
        String author = readOptional("Author [" + book.getAuthor() + "]: ");
        String category = readOptional("Category [" + book.getCategory() + "]: ");
        String year = readOptional("Year [" + book.getYear() + "]: ");
        String total = readOptional("Total copies [" + book.getTotalCopies() + "]: ");
        library.editBook(book.getIsbn(), title, author, category,
                year == null ? -1 : parseIntOr(year, -2),
                total == null ? -1 : parseIntOr(total, -2));
        System.out.println("  Saved changes.");
    }

    private void deleteBook() {
        Book book = library.findByIsbn(readLine("ISBN of the book to delete: "));
        if (book == null) {
            System.out.println("  ! Book not found.");
            return;
        }
        if (readLine("Delete \"" + book.getTitle() + "\"? (y/n): ").equalsIgnoreCase("y")) {
            library.deleteBook(book.getIsbn());
            System.out.println("  Deleted.");
        }
    }

    private void searchIsbn() {
        Book book = library.findByIsbn(readLine("ISBN: "));
        if (book == null) {
            System.out.println("  No book with that ISBN.");
        } else {
            printBookDetail(book);
        }
    }

    private void searchTitle() {
        String typedTitle = readLine("Title (or the start of it): ");
        DynamicArray<Book> found = library.searchByTitle(typedTitle);
        if (!found.isEmpty()) {
            printBooks(found);
            return;
        }
        System.out.println("  No title starts with \"" + typedTitle + "\".");
        DynamicArray<Library.Suggestion> suggestions = library.suggestTitles(typedTitle, 3);
        if (!suggestions.isEmpty()) {
            System.out.println("  Did you mean:");
            for (Library.Suggestion suggestion : suggestions) {
                System.out.printf("    - %s  (ISBN %s, %d edit%s away)%n", suggestion.book().getTitle(),
                        suggestion.book().getIsbn(), suggestion.distance(), suggestion.distance() == 1 ? "" : "s");
            }
        }
    }

    private void listSorted() {
        System.out.println("  Sort by: 1) Title  2) Author  3) Year  4) Category  5) Most available");
        int sortChoice = readInt("  Choose: ", 1, 5);
        Library.SortField sortField = Library.SortField.values()[sortChoice - 1];
        printBooks(library.sortedCatalog(sortField));
    }

    private void listCategory() {
        DynamicArray<String> categories = library.categories();
        System.out.print("  Categories: ");
        for (int i = 0; i < categories.size(); i++) {
            System.out.print((i > 0 ? ", " : "") + categories.get(i));
        }
        System.out.println();
        printBooks(library.booksInCategory(readLine("Category: ")));
    }

    // -------------------------------------------------------------- borrowers

    private void addBorrower() {
        String id = readLine("Borrower ID (e.g. student number): ");
        String name = readLine("Full name: ");
        String contact = readLine("Contact (email/phone, optional): ");
        Borrower borrower = library.addBorrower(id, name, contact);
        System.out.println("  Registered " + borrower.getName() + ".");
    }

    private void listBorrowers() {
        DynamicArray<Borrower> list = library.borrowersByName();
        if (list.isEmpty()) {
            System.out.println("  No borrowers yet.");
            return;
        }
        System.out.printf("  %-12s %-22s %-26s %s%n", "ID", "Name", "Contact", "Books out");
        for (Borrower borrower : list) {
            System.out.printf("  %-12s %-22s %-26s %d/%d%n", borrower.getId(), cut(borrower.getName(), 22),
                    cut(borrower.getContact(), 26), borrower.getActiveLoans(), Borrower.MAX_ACTIVE_LOANS);
        }
    }

    private void borrowerDetails() {
        Borrower borrower = library.findBorrower(readLine("Borrower ID: "));
        if (borrower == null) {
            System.out.println("  ! Borrower not found.");
            return;
        }
        System.out.println("  " + borrower.getName() + " (" + borrower.getId() + "), " + borrower.getContact());
        System.out.println("  Books out: " + borrower.getActiveLoans() + "/" + Borrower.MAX_ACTIVE_LOANS);
        System.out.println("  Borrowing history (oldest first):");
        if (borrower.getHistory().isEmpty()) {
            System.out.println("    (none)");
            return;
        }
        printTransactions(borrower.getHistory());
    }

    // ----------------------------------------------------------- transactions

    private void borrow() {
        String id = readLine("Borrower ID: ");
        String isbn = readLine("ISBN: ");
        Transaction loan = library.borrow(id, isbn);
        System.out.println("  Borrowed \"" + titleOf(loan.getIsbn()) + "\". Due on " + loan.getDueDate() + ".");
    }

    private void returnBook() {
        String id = readLine("Borrower ID: ");
        String isbn = readLine("ISBN: ");
        Transaction loan = library.returnBook(id, isbn);
        System.out.println("  Returned \"" + titleOf(loan.getIsbn()) + "\". It is now in the reshelving cart.");
        if (loan.getFine() > 0) {
            System.out.println("  Late by " + loan.daysLate(loan.getReturnDate()) + " day(s). Fine: PHP " + loan.getFine());
        }
    }

    private void reshelvingCart() {
        DynamicArray<Book> cart = library.cartContents();
        if (cart.isEmpty()) {
            System.out.println("  The reshelving cart is empty.");
            return;
        }
        System.out.println("  Cart (front of the queue first):");
        int i = 1;
        for (Book book : cart) {
            System.out.printf("   %2d. %s  [%s]%n", i++, book.getTitle(), book.getCategory());
        }
        int howManyToReshelve = readInt("How many books to reshelve now? (0 = none) ", 0, cart.size());
        for (Book book : library.reshelve(howManyToReshelve)) {
            System.out.println("  Reshelved \"" + book.getTitle() + "\" (" + book.getAvailableCopies() + " now on the shelf)");
        }
    }

    private void overdueReport() {
        DynamicArray<Transaction> list = library.overdueLoans();
        if (list.isEmpty()) {
            System.out.println("  No overdue books.");
            return;
        }
        System.out.println("  Overdue loans, most overdue first:");
        System.out.printf("  %-30s %-20s %-11s %5s %8s%n", "Title", "Borrower", "Due", "Days", "Fine so far");
        for (Transaction loan : list) {
            long daysLate = loan.daysLate(library.getToday());
            Borrower borrower = library.findBorrower(loan.getBorrowerId());
            System.out.printf("  %-30s %-20s %-11s %5d %8s%n", cut(titleOf(loan.getIsbn()), 30),
                    cut(borrower == null ? loan.getBorrowerId() : borrower.getName(), 20), loan.getDueDate(), daysLate,
                    "PHP " + daysLate * Transaction.FINE_PER_DAY);
        }
    }

    private void recordsByDate() {
        LocalDate from = readDate("From date (YYYY-MM-DD): ");
        LocalDate to = readDate("To date (YYYY-MM-DD): ");
        if (to.isBefore(from)) {
            System.out.println("  ! 'To' date is before 'From' date.");
            return;
        }
        DynamicArray<Transaction> list = library.transactionsBetween(from, to);
        if (list.isEmpty()) {
            System.out.println("  No borrowing records in that range.");
            return;
        }
        printTransactions(list);
    }

    private void recommendations() {
        Book book = library.findByIsbn(readLine("ISBN of a book: "));
        if (book == null) {
            System.out.println("  ! Book not found.");
            return;
        }
        DynamicArray<Graph.Visit<String>> visits = library.recommendations(book.getIsbn());
        if (visits.isEmpty()) {
            System.out.println("  No one who borrowed \"" + book.getTitle() + "\" has borrowed other books yet.");
            return;
        }
        System.out.println("  Readers of \"" + book.getTitle() + "\" also borrowed (closest first):");
        for (Graph.Visit<String> visit : visits) {
            String how = visit.distance() == 1 ? "same reader" : "2 steps away";
            System.out.println("    - " + titleOf(visit.vertex()) + "  (" + how + ")");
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
        for (Book book : books) {
            System.out.printf("  %-14s %-34s %-20s %-12s %4d %6s %4d%n", book.getIsbn(), cut(book.getTitle(), 34),
                    cut(book.getAuthor(), 20), cut(book.getCategory(), 12), book.getYear(),
                    book.getAvailableCopies() + "/" + book.getTotalCopies(), book.getInReshelving());
        }
        System.out.println("  (" + books.size() + " book" + (books.size() == 1 ? "" : "s") + ")");
    }

    private void printBookDetail(Book book) {
        System.out.println("  ISBN:      " + book.getIsbn());
        System.out.println("  Title:     " + book.getTitle());
        System.out.println("  Author:    " + book.getAuthor());
        System.out.println("  Category:  " + book.getCategory());
        System.out.println("  Year:      " + book.getYear());
        System.out.println("  Copies:    " + book.getTotalCopies() + " total, " + book.getAvailableCopies()
                + " on shelf, " + book.onLoan() + " on loan, " + book.getInReshelving() + " in reshelving cart");
    }

    private void printTransactions(Iterable<Transaction> list) {
        System.out.printf("  %-4s %-28s %-12s %-11s %-11s %-11s %s%n",
                "#", "Title", "Borrower", "Borrowed", "Due", "Returned", "Fine");
        for (Transaction loan : list) {
            String status = loan.getReturnDate() != null ? loan.getReturnDate().toString()
                    : (loan.isOverdue(library.getToday()) ? "OVERDUE" : "on loan");
            System.out.printf("  %-4d %-28s %-12s %-11s %-11s %-11s %s%n", loan.getId(), cut(titleOf(loan.getIsbn()), 28),
                    loan.getBorrowerId(), loan.getBorrowDate(), loan.getDueDate(), status,
                    loan.getFine() > 0 ? "PHP " + loan.getFine() : "-");
        }
    }

    private String titleOf(String isbn) {
        Book book = library.findByIsbn(isbn);
        return book == null ? "(deleted book " + isbn + ")" : book.getTitle();
    }

    private static String cut(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 1) + "~";
    }

    // ----------------------------------------------------------------- input

    /** Appends the latest change(s) to the journal file. */
    private void journal() {
        try {
            DataStore.appendJournal(library, DATA_DIR);
        } catch (IOException problem) {
            System.out.println("  ! Could not save: " + problem.getMessage());
        }
    }

    /** Writes a full snapshot (on exit); this also empties the journal. */
    private void save() {
        try {
            DataStore.save(library, DATA_DIR);
        } catch (IOException problem) {
            System.out.println("  ! Could not save: " + problem.getMessage());
        }
    }

    /** Reads a line; returns "0" at end of input so the program exits cleanly. */
    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!keyboard.hasNextLine()) return "0";
        String line = keyboard.nextLine().trim();
        if (line.length() > MAX_INPUT) { // a huge paste: keep it small (Library refuses over-long fields anyway)
            System.out.println("  ! Input too long; only the first " + MAX_INPUT + " characters were kept.");
            line = line.substring(0, MAX_INPUT);
        }
        return line;
    }

    /** Returns null when the user just presses Enter. */
    private String readOptional(String prompt) {
        String text = readLine(prompt);
        return text.isEmpty() ? null : text;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            int number = parseIntOr(text, Integer.MIN_VALUE);
            if (number >= min && number <= max) return number;
            System.out.println("  ! Enter a whole number from " + min + " to " + max + ".");
            if (!keyboard.hasNextLine()) return min;
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException problem) {
                System.out.println("  ! Use the format YYYY-MM-DD, e.g. " + library.getToday());
                if (!keyboard.hasNextLine()) return library.getToday();
            }
        }
    }

    private static int parseIntOr(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException problem) {
            return fallback;
        }
    }
}
