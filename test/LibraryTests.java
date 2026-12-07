import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import lms.core.DataStore;
import lms.core.Library;
import lms.core.LibraryException;
import lms.core.SeedData;
import lms.ds.DynamicArray;
import lms.ds.EditDistance;
import lms.ds.Graph;
import lms.ds.MinHeap;
import lms.model.Book;
import lms.model.Borrower;
import lms.model.Transaction;

/**
 * Test suite for the Library Management System (no external libraries needed).
 *
 * Run:  run-tests.bat   (or ./run-tests.sh, or "Run tests" in Eclipse)
 *
 * Three groups:
 *   1. Functional tests (F1-F20): the features, on the demo data.
 *   2. Input validation (V1-V5): bad input is refused with a message.
 *   3. Data structure checks (D1-D14): each structure and each optimization is
 *      compared with a slower, obviously correct version.
 *
 * java.util collections are used HERE only, to build the slow reference
 * answers; the program itself never uses them.
 */
public class LibraryTests {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        functionalTests();
        validationTests();
        dataStructureTests();
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // =====================================================================
    // 1. Functional tests
    // =====================================================================

    static void functionalTests() throws Exception {
        System.out.println("== Functional tests ==");
        Library lib = SeedData.create(DAY);

        DynamicArray<Book> az = lib.sortedCatalog(Library.SortField.TITLE);
        check("F1  list A to Z: 20 books in title order", az.size() == 20 && isSorted(az, byTitle()));

        DynamicArray<Book> byCat = lib.sortedCatalog(Library.SortField.CATEGORY);
        boolean stable = true;
        for (int i = 1; i < byCat.size(); i++) {
            Book a = byCat.get(i - 1), b = byCat.get(i);
            int c = a.getCategory().compareToIgnoreCase(b.getCategory());
            if (c > 0 || (c == 0 && byTitle().compare(a, b) > 0)) stable = false;
        }
        check("F2  sort by category keeps titles A to Z in each category (stable)", stable);

        check("F3  title prefix 'harry' finds both Harry Potter books", lib.searchByTitle("harry").size() == 2);

        DynamicArray<Library.Suggestion> s = lib.suggestTitles("Harry Poter", 3);
        check("F4  'Harry Poter' suggests both Harry Potter titles, 1 edit away",
                s.size() == 2 && s.get(0).distance() == 1 && s.get(1).distance() == 1);

        DynamicArray<Library.Suggestion> s2 = lib.suggestTitles("Algoritms", 3);
        check("F5  'Algoritms' suggests Algorithms",
                s2.size() >= 1 && s2.get(0).book().getTitle().equals("Algorithms"));

        Book b1984 = lib.findByIsbn("9780451524935");
        check("F6  ISBN lookup finds 1984 with 4 of 4 copies on the shelf",
                b1984 != null && b1984.getTitle().equals("1984") && b1984.getAvailableCopies() == 4);

        check("F7  author 'orwell' (index) and 'orw' (scan) both find 2 books",
                lib.searchByAuthor("orwell").size() == 2 && lib.searchByAuthor("orw").size() == 2);

        check("F8  category 'Computing' lists 5 books", lib.booksInCategory("Computing").size() == 5);

        check("F9  overdue report starts with Ana's 2 loans",
                lib.overdueLoans().size() == 2
                        && lib.overdueLoans().get(0).getBorrowerId().equals("2023-00101"));

        check("F10 borrowing while overdue is refused",
                refused(() -> lib.borrow("2023-00101", "9780547928227"), "overdue"));

        check("F11 borrowing a second copy of the same book is refused",
                refused(() -> lib.borrow("2023-00104", "9780547928227"), "already has"));

        Transaction late = lib.returnBook("2023-00101", "9780321573513");
        check("F12 late return: PHP 20 fine and the book goes into the cart",
                late.getFine() == 20 && lib.findByIsbn("9780321573513").getInReshelving() == 1);

        DynamicArray<Book> first = lib.reshelve(1);
        check("F13 reshelving is first in, first out (El Filibusterismo first)",
                first.size() == 1 && first.get(0).getTitle().equals("El Filibusterismo"));

        DynamicArray<Graph.Visit<String>> rec = lib.recommendations("9780451524935");
        List<String> d1 = new ArrayList<>(), d2 = new ArrayList<>();
        for (Graph.Visit<String> v : rec) (v.distance() == 1 ? d1 : d2).add(lib.findByIsbn(v.vertex()).getTitle());
        Collections.sort(d1);
        Collections.sort(d2);
        check("F14 'readers also borrowed' for 1984: BFS distance 1 then 2",
                d1.equals(List.of("Animal Farm", "Introduction to Algorithms"))
                        && d2.equals(List.of("Algorithms", "Clean Code")));

        DynamicArray<Transaction> range = lib.transactionsBetween(DAY.minusDays(20), DAY.minusDays(10));
        List<Integer> ids = new ArrayList<>();
        for (Transaction t : range) ids.add(t.getId());
        check("F15 records 20 to 10 days ago (binary search): transactions 8 to 12",
                ids.equals(List.of(8, 9, 10, 11, 12)));

        lib.addBook("9999999999999", "Test Book", "A. Writer", "Fiction", 2020, 2);
        boolean added = lib.findByIsbn("9999999999999") != null;
        lib.undo();
        check("F16 add a book, then undo removes it", added && lib.findByIsbn("9999999999999") == null);

        lib.deleteBook("9780393354324");
        boolean gone = lib.findByIsbn("9780393354324") == null;
        lib.undo();
        check("F17 delete a book, then undo restores it", gone && lib.findByIsbn("9780393354324") != null);

        Borrower nb = lib.addBorrower("2024-00001", "Test User", "");
        check("F18 register a borrower with a blank contact (shown as '-')", nb.getContact().equals("-"));

        lib.advanceDays(20);
        DynamicArray<Transaction> od = lib.overdueLoans();
        int naive = 0;
        for (Transaction t : lib.allTransactions()) if (t.isOverdue(lib.getToday())) naive++;
        check("F19 after 20 days: 6 overdue loans, earliest due first",
                od.size() == 6 && od.size() == naive && isSortedByDue(od));

        Path dir = Files.createTempDirectory("lms-test");
        DataStore.save(lib, dir);
        lib.borrow("2024-00001", "9780451524935");
        lib.reshelve(2);
        DataStore.appendJournal(lib, dir);
        Library reloaded = DataStore.load(dir);
        check("F20 save, more changes in the journal, reload: same library", state(lib).equals(state(reloaded)));
    }

    // =====================================================================
    // 2. Input validation
    // =====================================================================

    static void validationTests() {
        System.out.println("== Input validation ==");
        Library lib = SeedData.create(DAY);
        check("V1  blank title is refused",
                refused(() -> lib.addBook("111", " ", "A", "B", 2000, 1), "cannot be empty"));
        check("V2  duplicate ISBN is refused",
                refused(() -> lib.addBook("9780451524935", "X", "A", "B", 2000, 1), "already exists"));
        check("V3  a year in the future is refused",
                refused(() -> lib.addBook("112", "X", "A", "B", 3000, 1), "Year"));
        check("V4  total copies below the number on loan is refused",
                refused(() -> lib.editBook("9780321573513", null, null, null, -1, 0), "at least"));
        check("V5  deleting a book with copies on loan is refused",
                refused(() -> lib.deleteBook("9780321573513"), "Cannot delete"));
    }

    // =====================================================================
    // 3. Data structure checks against slower reference versions
    // =====================================================================

    static void dataStructureTests() throws Exception {
        System.out.println("== Data structure checks ==");
        Random r = new Random(7);

        boolean ok = true;
        for (int t = 0; t < 3000 && ok; t++) {
            String a = randomWord(r, 9), b = randomWord(r, 9);
            ok = EditDistance.compute(a, b) == fullTableEditDistance(a, b);
        }
        check("D1  two-row edit distance matches the full DP table (3,000 random pairs)", ok);

        ok = true;
        for (int t = 0; t < 4000 && ok; t++) {
            String a = randomWord(r, 7), b = randomWord(r, 12);
            int lim = 1 + r.nextInt(3);
            ok = EditDistance.prefixDistanceWithin(a, b, lim) == bruteBestPrefix(a, b, lim);
        }
        check("D2  early-exit prefix edit distance matches brute force (4,000 random cases)", ok);

        MinHeap<Integer> h = new MinHeap<>(Integer::compare);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 500; i++) { int v = r.nextInt(1000); h.insert(v); all.add(v); }
        Collections.sort(all);
        List<Integer> small = new ArrayList<>();
        for (int v : h.smallestWhile(v -> v < 300)) small.add(v);
        List<Integer> expected = new ArrayList<>();
        for (int v : all) if (v < 300) expected.add(v);
        List<Integer> drained = new ArrayList<>();
        while (!h.isEmpty()) drained.add(h.poll());
        check("D3  heap smallestWhile reads the smallest items in order without changing the heap",
                small.equals(expected) && drained.equals(all));

        MinHeap<int[]> ih = new MinHeap<>(Comparator.comparingInt((int[] x) -> x[0]));
        List<int[]> items = new ArrayList<>();
        for (int i = 0; i < 400; i++) { int[] x = {r.nextInt(1000)}; items.add(x); ih.insert(x); }
        Collections.shuffle(items, r);
        for (int i = 0; i < 200; i++) ih.remove(items.get(i));
        List<Integer> rest = new ArrayList<>();
        for (int i = 200; i < 400; i++) rest.add(items.get(i)[0]);
        Collections.sort(rest);
        List<Integer> got = new ArrayList<>();
        while (!ih.isEmpty()) got.add(ih.poll()[0]);
        check("D4  indexed heap: removing 200 of 400 items keeps heap order", got.equals(rest));

        Graph<String> g = new Graph<>();
        g.addEdge("a", "b"); g.addEdge("a", "b"); g.addEdge("b", "a"); g.addEdge("b", "c");
        boolean dup = g.edgeCount() == 2;
        g.removeVertex("b");
        check("D5  graph ignores duplicate edges and removeVertex drops its edges",
                dup && g.edgeCount() == 0 && g.vertexCount() == 2);

        Library lib = SeedData.create(DAY);
        boolean cat = true;
        for (String c : lib.categories()) {
            List<String> scan = new ArrayList<>(), idx = new ArrayList<>();
            for (Book b : lib.sortedCatalog(Library.SortField.TITLE)) if (b.getCategory().equalsIgnoreCase(c)) scan.add(b.getIsbn());
            for (Book b : lib.booksInCategory(c)) idx.add(b.getIsbn());
            if (!scan.equals(idx)) cat = false;
        }
        check("D6  category index gives the same books, A to Z, as a full scan", cat && lib.categories().size() == 6);

        lib.editBook("9780393354324", null, null, "Science", -1, -1);
        boolean moved = lib.booksInCategory("Science").size() == 1 && lib.booksInCategory("History").size() == 1;
        lib.undo();
        check("D7  editing a category moves the book; undo moves it back",
                moved && lib.booksInCategory("Science").isEmpty() && lib.booksInCategory("History").size() == 2);

        lib.editBook("9780547928227", null, "John Tolkien", null, -1, -1);
        boolean authorOk = lib.searchByAuthor("john").size() == 1 && lib.searchByAuthor("tolkien").size() == 1;
        lib.undo();
        check("D8  author index follows an author edit", authorOk && lib.searchByAuthor("john").isEmpty());

        DynamicArray<Book> y1 = lib.sortedCatalog(Library.SortField.YEAR);
        lib.addBook("111", "Ancient Book", "Someone", "History", 1001, 1);
        DynamicArray<Book> y2 = lib.sortedCatalog(Library.SortField.YEAR);
        lib.undo();
        check("D9  sort cache re-sorts after a book is added",
                y1.size() == 20 && y2.size() == 21 && y2.get(0).getIsbn().equals("111"));

        lib.deleteBook("9780393354324");
        lib.deleteBook("9780061120084");
        boolean consistent = lib.allBooks().size() == 18;
        for (Book b : lib.allBooks()) if (lib.findByIsbn(b.getIsbn()) != b) consistent = false;
        lib.undo();
        lib.undo();
        check("D10 swap-delete from the catalog keeps every index consistent",
                consistent && lib.allBooks().size() == 20 && lib.searchByTitle("").size() == 20);

        lib.returnBook("2023-00101", "9780321573513");
        check("D11 a return removes the loan from the heap at once",
                lib.overdueLoans().size() == 1 && lib.activeLoansByDueDate().size() == 6);
        check("D12 returning the same book twice is refused",
                refused(() -> lib.returnBook("2023-00101", "9780321573513"), "no active loan"));

        Path dir = Files.createTempDirectory("lms-journal");
        Library live = SeedData.create(DAY);
        DataStore.save(live, dir);
        live.addBook("222", "Journal Book", "A. Writer", "Fiction", 2020, 2);
        live.editBook("222", "Journal Book 2", null, null, -1, 3);
        live.addBorrower("X1", "Xavier", "");
        live.borrow("X1", "222");
        live.returnBook("2023-00101", "9780321573513");
        live.reshelve(2);
        live.deleteBook("9780393354324");
        live.undo();
        live.advanceDays(5);
        live.borrow("X1", "9780451524935");
        DataStore.appendJournal(live, dir);
        long lines = Files.readAllLines(dir.resolve("journal.txt")).size();
        check("D13 the journal gets one line per change (10 changes, 10 lines)", lines == 10);
        check("D14 snapshot + journal replay rebuilds exactly the same library",
                state(live).equals(state(DataStore.load(dir))));
    }

    // =====================================================================
    // helpers
    // =====================================================================

    static void check(String name, boolean ok) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
        if (ok) passed++; else failed++;
    }

    static boolean refused(Runnable action, String messagePart) {
        try {
            action.run();
            return false;
        } catch (LibraryException e) {
            return e.getMessage().contains(messagePart);
        }
    }

    static Comparator<Book> byTitle() {
        return Comparator.comparing((Book b) -> b.getTitle().toLowerCase());
    }

    static boolean isSorted(DynamicArray<Book> books, Comparator<Book> cmp) {
        for (int i = 1; i < books.size(); i++) if (cmp.compare(books.get(i - 1), books.get(i)) > 0) return false;
        return true;
    }

    static boolean isSortedByDue(DynamicArray<Transaction> list) {
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).getDueDate().isBefore(list.get(i - 1).getDueDate())) return false;
        }
        return true;
    }

    /** A text fingerprint of everything that matters, to compare two libraries. */
    static String state(Library lib) {
        StringBuilder sb = new StringBuilder(lib.getToday() + "|" + lib.getNextTransactionId() + "\n");
        for (Book b : lib.sortedCatalog(Library.SortField.TITLE)) {
            sb.append(b.getIsbn()).append(b.getTitle()).append(b.getAuthor()).append(b.getCategory())
              .append(b.getYear()).append(b.getTotalCopies()).append(b.getAvailableCopies())
              .append(b.getInReshelving()).append('\n');
        }
        for (Borrower b : lib.borrowersByName()) sb.append(b.getId()).append(b.getActiveLoans()).append('\n');
        for (Transaction t : lib.allTransactions()) {
            sb.append(t.getId()).append(t.getIsbn()).append(t.getReturnDate()).append(t.getFine()).append('\n');
        }
        for (Book b : lib.cartContents()) sb.append("cart ").append(b.getIsbn()).append('\n');
        return sb.toString();
    }

    static int fullTableEditDistance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                d[i][j] = a.charAt(i - 1) == b.charAt(j - 1) ? d[i - 1][j - 1]
                        : 1 + Math.min(d[i - 1][j - 1], Math.min(d[i - 1][j], d[i][j - 1]));
            }
        }
        return d[a.length()][b.length()];
    }

    static int bruteBestPrefix(String a, String b, int limit) {
        int best = limit + 1;
        for (int j = 0; j <= b.length(); j++) {
            if (Math.abs(j - a.length()) <= limit) best = Math.min(best, fullTableEditDistance(a, b.substring(0, j)));
        }
        return Math.min(best, limit + 1);
    }

    static String randomWord(Random r, int maxLen) {
        int n = r.nextInt(maxLen);
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) s.append((char) ('a' + r.nextInt(3)));
        return s.toString();
    }
}
