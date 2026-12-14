package lms.core;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
 *   meta.txt          today|nextTransactionId|snapshotNumber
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
 *
 * SAFETY (so a crash or a damaged file cannot silently lose or corrupt data):
 *  - Snapshot files are written to *.tmp, flushed to disk, then renamed into
 *    place (a rename is atomic); meta.txt is renamed last.
 *  - Each snapshot has a number. The journal's first line, "SNAPSHOT|n", says
 *    which snapshot it continues. If a crash left an old journal next to a
 *    newer snapshot, the numbers differ and the old journal is ignored instead
 *    of being applied twice.
 *  - A journal line is written with its newline in one write. A last line
 *    without a newline is a half-written one (the program was killed) and is
 *    skipped.
 *  - Every journal append is flushed to disk before the menu continues.
 *  - After loading, the data is checked against itself (see Library.verifyIntegrity).
 *  - The data files are readable by their owner only, where the system allows.
 */
public final class DataStore {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final String JOURNAL_HEADER = "SNAPSHOT|";

    /** A note about the last load (for example, a skipped half-written line), or null. */
    private static String warning;

    private DataStore() {
    }

    public static boolean exists(Path dir) {
        return Files.exists(dir.resolve("meta.txt"));
    }

    /** Returns the note left by the last load() and clears it. */
    public static String takeWarning() {
        String note = warning;
        warning = null;
        return note;
    }

    /**
     * Moves the whole data folder to a new folder beside it (named with the label
     * and the time) instead of deleting it, and returns that folder's path.
     * Returns null when there is no data folder.
     */
    public static Path backup(Path dir, String label) throws IOException {
        if (!Files.exists(dir)) return null;
        Path target = dir.resolveSibling(dir.getFileName() + "-" + label + "-" + LocalDateTime.now().format(STAMP));
        Files.move(dir, target);
        return target;
    }

    public static void save(Library lib, Path dir) throws IOException {
        Files.createDirectories(dir);
        long snapshotNumber = lib.getSnapshotSeq() + 1;

        StringBuilder books = new StringBuilder();
        for (Book book : lib.allBooks()) {
            books.append(book.getIsbn()).append('|').append(book.getTitle()).append('|').append(book.getAuthor()).append('|')
                 .append(book.getCategory()).append('|').append(book.getYear()).append('|').append(book.getTotalCopies()).append('|')
                 .append(book.getAvailableCopies()).append('|').append(book.getInReshelving()).append('\n');
        }
        StringBuilder borrowers = new StringBuilder();
        for (Borrower borrower : lib.borrowersByName()) {
            borrowers.append(borrower.getId()).append('|').append(borrower.getName()).append('|').append(borrower.getContact()).append('\n');
        }
        StringBuilder loanLines = new StringBuilder();
        for (Transaction transaction : lib.allTransactions()) {
            loanLines.append(transaction.getId()).append('|').append(transaction.getIsbn()).append('|').append(transaction.getBorrowerId()).append('|')
               .append(transaction.getBorrowDate()).append('|').append(transaction.getDueDate()).append('|')
               .append(transaction.getReturnDate() == null ? "-" : transaction.getReturnDate().toString()).append('|')
               .append(transaction.getFine()).append('\n');
        }
        StringBuilder cart = new StringBuilder();
        for (Book book : lib.cartContents()) cart.append(book.getIsbn()).append('\n'); // keeps the queue order
        String meta = lib.getToday() + "|" + lib.getNextTransactionId() + "|" + snapshotNumber + "\n";

        // 1. write everything to temporary files first, so the old snapshot stays whole until now
        writeTemp(dir, "books.txt", books.toString());
        writeTemp(dir, "borrowers.txt", borrowers.toString());
        writeTemp(dir, "transactions.txt", loanLines.toString());
        writeTemp(dir, "cart.txt", cart.toString());
        writeTemp(dir, "meta.txt", meta);
        // 2. rename them into place; meta.txt last, because it names the snapshot number
        commit(dir, "books.txt");
        commit(dir, "borrowers.txt");
        commit(dir, "transactions.txt");
        commit(dir, "cart.txt");
        commit(dir, "meta.txt");

        Files.deleteIfExists(dir.resolve("journal.txt")); // the snapshot now includes it
        lib.setSnapshotSeq(snapshotNumber);
        lib.markSaved();
        restrictAccess(dir);
    }

    /** Appends the changes made since the last save to journal.txt: O(1) per change. */
    public static void appendJournal(Library lib, Path dir) throws IOException {
        DynamicArray<String> ops = lib.drainOps();
        if (ops.isEmpty()) return;
        Files.createDirectories(dir);
        Path journal = dir.resolve("journal.txt");
        StringBuilder journalText = new StringBuilder();
        if (!Files.exists(journal) || Files.size(journal) == 0) {
            journalText.append(JOURNAL_HEADER).append(lib.getSnapshotSeq()).append('\n');
        }
        for (String operation : ops) journalText.append(operation).append('\n');
        byte[] bytes = journalText.toString().getBytes(StandardCharsets.UTF_8);
        try (FileChannel channel = FileChannel.open(journal, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true); // on disk before we carry on: a crash cannot lose a change we reported as done
        }
        restrictAccess(dir);
    }

    /** Re-applies one journal line through the normal Library method. */
    private static void replay(Library lib, String line) {
        String[] parts = line.split("\\|", -1);
        switch (parts[0]) {
            case "ADDBOOK" -> lib.addBook(parts[1], parts[2], parts[3], parts[4], Integer.parseInt(parts[5]), Integer.parseInt(parts[6]));
            case "EDIT" -> lib.editBook(parts[1], orNull(parts[2]), orNull(parts[3]), orNull(parts[4]),
                    Integer.parseInt(parts[5]), Integer.parseInt(parts[6]));
            case "DELETE" -> lib.deleteBook(parts[1]);
            case "UNDO" -> lib.undo();
            case "ADDBORROWER" -> lib.addBorrower(parts[1], parts[2], parts[3]);
            case "BORROW" -> lib.borrow(parts[1], parts[2]);
            case "RETURN" -> lib.returnBook(parts[1], parts[2]);
            case "RESHELVE" -> lib.reshelve(Integer.parseInt(parts[1]));
            case "ADVANCE" -> lib.advanceDays(Integer.parseInt(parts[1]));
            default -> throw new IllegalStateException("unknown operation " + parts[0]);
        }
    }

    private static String orNull(String text) {
        return text.isEmpty() ? null : text;
    }

    /**
     * Loads the library. Any problem with the saved files (a missing field, a
     * bad number or date, a line that breaks a rule, totals that do not add up)
     * is reported as an IOException that names the file and line, never as a
     * half-loaded library.
     */
    public static Library load(Path dir) throws IOException {
        warning = null;
        String file = "meta.txt";
        int lineNo = 0;
        try {
            String[] meta = Files.readString(dir.resolve(file), StandardCharsets.UTF_8).trim().split("\\|");
            Library lib = new Library(LocalDate.parse(meta[0]));
            lib.loadClock(LocalDate.parse(meta[0]), Integer.parseInt(meta[1]));
            long snapshotNumber = meta.length > 2 ? Long.parseLong(meta[2]) : 0; // older saves have no number
            lib.setSnapshotSeq(snapshotNumber);

            file = "books.txt";
            lineNo = 0;
            for (String line : lines(dir.resolve(file))) {
                lineNo++;
                String[] parts = fields(line, 8);
                Book book = new Book(parts[0], parts[1], parts[2], parts[3], Integer.parseInt(parts[4]), Integer.parseInt(parts[5]));
                book.setAvailableCopies(Integer.parseInt(parts[6]));
                book.setInReshelving(Integer.parseInt(parts[7]));
                lib.loadBook(book);
            }

            file = "borrowers.txt";
            lineNo = 0;
            for (String line : lines(dir.resolve(file))) {
                lineNo++;
                String[] parts = fields(line, 3);
                lib.loadBorrower(new Borrower(parts[0], parts[1], parts[2]));
            }

            // Transactions must be replayed in time order (id order), so sort them first.
            file = "transactions.txt";
            lineNo = 0;
            DynamicArray<Transaction> loans = new DynamicArray<>();
            for (String line : lines(dir.resolve(file))) {
                lineNo++;
                String[] parts = fields(line, 7);
                Transaction transaction = new Transaction(Integer.parseInt(parts[0]), parts[1], parts[2],
                        LocalDate.parse(parts[3]), LocalDate.parse(parts[4]));
                if (!parts[5].equals("-")) transaction.restoreReturn(LocalDate.parse(parts[5]), Integer.parseInt(parts[6]));
                loans.add(transaction);
            }
            for (Transaction transaction : MergeSort.sort(loans, Comparator.comparingInt(Transaction::getId))) {
                lib.loadTransaction(transaction);
            }

            // Reshelving cart in its saved order (older saves without cart.txt: one entry per copy).
            file = "cart.txt";
            lineNo = 0;
            if (Files.exists(dir.resolve(file))) {
                for (String isbn : lines(dir.resolve(file))) {
                    lineNo++;
                    lib.loadCartEntry(isbn.trim());
                }
            } else {
                for (Book book : lib.allBooks()) {
                    for (int i = 0; i < book.getInReshelving(); i++) lib.loadCartEntry(book.getIsbn());
                }
            }
            file = "saved data";
            lib.verifyIntegrity();

            file = "journal.txt";
            lineNo = 0;
            replayJournal(lib, dir.resolve(file), snapshotNumber);
            lib.clearUndo();
            lib.markSaved(); // replayed changes are already on disk (in the journal)
            return lib;
        } catch (IOException problem) {
            throw problem;
        } catch (RuntimeException problem) {
            String where = lineNo > 0 ? " (line " + lineNo + ")" : "";
            throw new IOException("Saved data is damaged in " + file + where + ": " + problem.getMessage(), problem);
        }
    }

    /** Replays journal.txt on top of the snapshot numbered seq. */
    private static void replayJournal(Library lib, Path journal, long snapshotNumber) throws IOException {
        if (!Files.exists(journal)) return;
        String text = Files.readString(journal, StandardCharsets.UTF_8);
        if (text.isEmpty()) return;
        int lastNewline = text.lastIndexOf('\n');
        if (lastNewline < 0) { // not even one complete line
            warning = "Skipped a half-written change at the end of the journal.";
            return;
        }
        if (lastNewline < text.length() - 1) {
            warning = "Skipped a half-written change at the end of the journal (the program was stopped while saving).";
        }
        String[] journalLines = text.substring(0, lastNewline).split("\n", -1);
        int firstOperationLine = 0;
        if (journalLines[0].startsWith(JOURNAL_HEADER)) {
            long journalSeq;
            try {
                journalSeq = Long.parseLong(journalLines[0].substring(JOURNAL_HEADER.length()).trim());
            } catch (NumberFormatException problem) {
                throw new IOException("Saved data is damaged in journal.txt (line 1): bad snapshot number");
            }
            if (journalSeq != snapshotNumber) { // left over from before a newer snapshot: already included in it
                warning = "Ignored an old journal that the latest snapshot already includes.";
                return;
            }
            firstOperationLine = 1;
        }
        for (int i = firstOperationLine; i < journalLines.length; i++) {
            if (journalLines[i].isBlank()) continue;
            try {
                replay(lib, journalLines[i]);
            } catch (RuntimeException problem) {
                throw new IOException("Saved data is damaged in journal.txt (line " + (i + 1) + "): " + problem.getMessage(), problem);
            }
        }
    }

    /** Splits a saved line and checks it has exactly n fields. */
    private static String[] fields(String line, int expectedCount) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != expectedCount) throw new IllegalArgumentException("expected " + expectedCount + " fields but found " + parts.length);
        return parts;
    }

    /** Reads the non-blank lines of a file into our own DynamicArray (the file API hands back a java.util list, copied once here). */
    private static DynamicArray<String> lines(Path file) throws IOException {
        DynamicArray<String> out = new DynamicArray<>();
        if (!Files.exists(file)) return out;
        for (String fileLine : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (!fileLine.isBlank()) out.add(fileLine);
        }
        return out;
    }

    /** Writes content to name.tmp and flushes it to disk. */
    private static void writeTemp(Path dir, String name, String content) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        try (FileChannel channel = FileChannel.open(dir.resolve(name + ".tmp"), StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    /** Replaces name with name.tmp in one atomic step. */
    private static void commit(Path dir, String name) throws IOException {
        Files.move(dir.resolve(name + ".tmp"), dir.resolve(name),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Owner-only access to the data folder and files (borrower contacts are personal data). Skipped where unsupported (Windows). */
    private static void restrictAccess(Path dir) {
        try {
            if (!dir.getFileSystem().supportedFileAttributeViews().contains("posix")) return;
            Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwx------"));
            try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
                for (Path dataFile : files) Files.setPosixFilePermissions(dataFile, PosixFilePermissions.fromString("rw-------"));
            }
        } catch (IOException | UnsupportedOperationException problem) {
            // best effort: the app works the same without it
        }
    }
}
