package lms.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.Comparator;

import lms.ds.DynamicArray;
import lms.ds.MergeSort;
import lms.model.Book;
import lms.model.Borrower;
import lms.model.Transaction;

/**
 * Saves and loads the library as pipe-separated text files in a folder.
 *
 * SNAPSHOT (the whole library, written on exit or with Save):
 *   meta.txt          today|nextTransactionId
 *   books.txt         isbn|title|author|category|year|total|available|inReshelving
 *   borrowers.txt     id|name|contact
 *   transactions.txt  id|isbn|borrowerId|borrowDate|dueDate|returnDate or -|fine
 *   cart.txt          ISBNs in the reshelving cart, front of the queue first
 *
 * JOURNAL (journal.txt): while the program runs, each change is APPENDED as
 * one line, e.g. "BORROW|2023-00101|9780451524935". Appending one line costs
 * O(1), instead of rewriting every file (O(n + T)) after each change.
 * Loading reads the snapshot, then replays the journal's lines in order
 * through the normal Library methods. Writing a new snapshot empties the
 * journal.
 */
public final class DataStore {

    private DataStore() {
    }

    public static boolean exists(Path dir) {
        return Files.exists(dir.resolve("meta.txt"));
    }

    public static void save(Library lib, Path dir) throws IOException {
        Files.createDirectories(dir);

        write(dir.resolve("meta.txt"), lib.getToday() + "|" + lib.getNextTransactionId() + "\n");

        StringBuilder sb = new StringBuilder();
        for (Book b : lib.allBooks()) {
            sb.append(String.join("|", b.getIsbn(), b.getTitle(), b.getAuthor(), b.getCategory(),
                    String.valueOf(b.getYear()), String.valueOf(b.getTotalCopies()),
                    String.valueOf(b.getAvailableCopies()), String.valueOf(b.getInReshelving())))
              .append('\n');
        }
        write(dir.resolve("books.txt"), sb.toString());

        sb = new StringBuilder();
        for (Borrower b : lib.borrowersByName()) {
            sb.append(String.join("|", b.getId(), b.getName(), b.getContact())).append('\n');
        }
        write(dir.resolve("borrowers.txt"), sb.toString());

        sb = new StringBuilder();
        for (Transaction t : lib.allTransactions()) {
            sb.append(String.join("|", String.valueOf(t.getId()), t.getIsbn(), t.getBorrowerId(),
                    t.getBorrowDate().toString(), t.getDueDate().toString(),
                    t.getReturnDate() == null ? "-" : t.getReturnDate().toString(),
                    String.valueOf(t.getFine())))
              .append('\n');
        }
        write(dir.resolve("transactions.txt"), sb.toString());
        sb = new StringBuilder();
        for (Book b : lib.cartContents()) sb.append(b.getIsbn()).append('\n'); // keeps the queue order
        write(dir.resolve("cart.txt"), sb.toString());

        Files.deleteIfExists(dir.resolve("journal.txt")); // the snapshot now includes it
        lib.markSaved();
    }

    /** Appends the changes made since the last save to journal.txt: O(1) per change. */
    public static void appendJournal(Library lib, Path dir) throws IOException {
        DynamicArray<String> ops = lib.drainOps();
        if (ops.isEmpty()) return;
        Files.createDirectories(dir);
        StringBuilder sb = new StringBuilder();
        for (String op : ops) sb.append(op).append('\n');
        Files.writeString(dir.resolve("journal.txt"), sb.toString(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Re-applies one journal line through the normal Library method. */
    private static void replay(Library lib, String line) {
        String[] f = line.split("\\|", -1);
        switch (f[0]) {
            case "ADDBOOK" -> lib.addBook(f[1], f[2], f[3], f[4], Integer.parseInt(f[5]), Integer.parseInt(f[6]));
            case "EDIT" -> lib.editBook(f[1], orNull(f[2]), orNull(f[3]), orNull(f[4]),
                    Integer.parseInt(f[5]), Integer.parseInt(f[6]));
            case "DELETE" -> lib.deleteBook(f[1]);
            case "UNDO" -> lib.undo();
            case "ADDBORROWER" -> lib.addBorrower(f[1], f[2], f[3]);
            case "BORROW" -> lib.borrow(f[1], f[2]);
            case "RETURN" -> lib.returnBook(f[1], f[2]);
            case "RESHELVE" -> lib.reshelve(Integer.parseInt(f[1]));
            case "ADVANCE" -> lib.advanceDays(Integer.parseInt(f[1]));
            default -> throw new IllegalStateException("Unknown journal line: " + line);
        }
    }

    private static String orNull(String s) {
        return s.isEmpty() ? null : s;
    }

    public static Library load(Path dir) throws IOException {
        String[] meta = Files.readString(dir.resolve("meta.txt"), StandardCharsets.UTF_8).trim().split("\\|");
        Library lib = new Library(LocalDate.parse(meta[0]));
        lib.loadClock(LocalDate.parse(meta[0]), Integer.parseInt(meta[1]));

        for (String line : lines(dir.resolve("books.txt"))) {
            String[] f = line.split("\\|", -1);
            Book b = new Book(f[0], f[1], f[2], f[3], Integer.parseInt(f[4]), Integer.parseInt(f[5]));
            b.setAvailableCopies(Integer.parseInt(f[6]));
            b.setInReshelving(Integer.parseInt(f[7]));
            lib.loadBook(b);
        }

        for (String line : lines(dir.resolve("borrowers.txt"))) {
            String[] f = line.split("\\|", -1);
            lib.loadBorrower(new Borrower(f[0], f[1], f[2]));
        }

        // Transactions must be replayed in time order (id order), so sort them first.
        DynamicArray<Transaction> txs = new DynamicArray<>();
        for (String line : lines(dir.resolve("transactions.txt"))) {
            String[] f = line.split("\\|", -1);
            Transaction t = new Transaction(Integer.parseInt(f[0]), f[1], f[2],
                    LocalDate.parse(f[3]), LocalDate.parse(f[4]));
            if (!f[5].equals("-")) t.restoreReturn(LocalDate.parse(f[5]), Integer.parseInt(f[6]));
            txs.add(t);
        }
        for (Transaction t : MergeSort.sort(txs, Comparator.comparingInt(Transaction::getId))) {
            lib.loadTransaction(t);
        }

        // Reshelving cart in its saved order (older saves without cart.txt: one entry per copy).
        if (Files.exists(dir.resolve("cart.txt"))) {
            for (String isbn : lines(dir.resolve("cart.txt"))) lib.loadCartEntry(isbn.trim());
        } else {
            for (Book b : lib.allBooks()) {
                for (int i = 0; i < b.getInReshelving(); i++) lib.loadCartEntry(b.getIsbn());
            }
        }

        for (String line : lines(dir.resolve("journal.txt"))) {
            replay(lib, line);
        }
        lib.clearUndo();
        lib.markSaved(); // replayed changes are already on disk (in the journal)
        return lib;
    }

    /** Reads the non-blank lines of a file into our own DynamicArray (the file API hands back a java.util list, copied once here). */
    private static DynamicArray<String> lines(Path file) throws IOException {
        DynamicArray<String> out = new DynamicArray<>();
        if (!Files.exists(file)) return out;
        for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (!l.isBlank()) out.add(l);
        }
        return out;
    }

    private static void write(Path file, String content) throws IOException {
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
