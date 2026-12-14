package lms.core;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Locale;

import lms.ds.ArrayStack;
import lms.ds.AVLTree;
import lms.ds.BinarySearch;
import lms.ds.DynamicArray;
import lms.ds.EditDistance;
import lms.ds.Graph;
import lms.ds.HashTable;
import lms.ds.LinkedQueue;
import lms.ds.MergeSort;
import lms.ds.MinHeap;
import lms.model.Book;
import lms.model.Borrower;
import lms.model.Transaction;

/**
 * The library's business logic. It owns every data structure and keeps them
 * in sync. The console menu (Main) only calls these methods.
 *
 * Data structure map:
 *   booksByIsbn ....... HashTable    ISBN -> Book, O(1) lookup
 *   titleIndex ........ AVLTree      sorted by title, prefix search
 *   catalog ........... DynamicArray every book, input to merge sort
 *   catalogPos ........ HashTable    ISBN -> position in catalog (O(1) delete)
 *   categoryIndex ..... HashTable -> AVLTree  category -> its books, A to Z
 *   authorIndex ....... HashTable    author name word -> books
 *   sortCache ......... remembers each sorted list until a book changes
 *   borrowers ......... HashTable    Borrower ID -> Borrower
 *   (borrower history)  SinglyLinkedList inside each Borrower
 *   transactionLog .... DynamicArray in time order, binary search by date
 *   (active loans) .... HashTable inside each Borrower, ISBN -> loan
 *   dueHeap ........... MinHeap      active loans by due date (indexed, O(log n) remove)
 *   reshelvingCart .... LinkedQueue  returned books waiting to be reshelved
 *   undoStack ......... ArrayStack   undo add / edit / delete
 *   coBorrowGraph ..... Graph + BFS  "readers also borrowed"
 *   suggestTitles() ... EditDistance (DP) "did you mean?"
 */
public class Library {

    // Limits on what can be stored, so one bad or huge input cannot exhaust memory,
    // overflow a number, or break the saved files.
    public static final int MAX_TEXT = 200;      // longest title, author, category, name or contact
    public static final int MAX_CODE = 32;       // longest ISBN or borrower ID
    public static final int MAX_COPIES = 10_000; // most copies of one book
    public static final int MAX_ADVANCE_DAYS = 3650;

    public enum SortField { TITLE, AUTHOR, YEAR, CATEGORY, AVAILABILITY }

    /** A "did you mean" result: a book and how many edits away its title is. */
    public record Suggestion(Book book, int distance) {
    }

    private final HashTable<String, Book> booksByIsbn = new HashTable<>();
    private final AVLTree<Book> titleIndex = new AVLTree<>();
    private final DynamicArray<Book> catalog = new DynamicArray<>();
    private final HashTable<String, Integer> catalogPos = new HashTable<>(); // ISBN -> index in catalog
    private final HashTable<String, Borrower> borrowers = new HashTable<>();
    private final DynamicArray<Transaction> transactionLog = new DynamicArray<>();
    private final MinHeap<Transaction> dueHeap = new MinHeap<>(
            Comparator.comparing(Transaction::getDueDate).thenComparingInt(Transaction::getId));
    private final LinkedQueue<Book> reshelvingCart = new LinkedQueue<>();
    private final ArrayStack<UndoAction> undoStack = new ArrayStack<>();
    private final Graph<String> coBorrowGraph = new Graph<>();
    private final HashTable<String, AVLTree<Book>> categoryIndex = new HashTable<>(); // lower-case name -> books
    private final HashTable<String, String> categoryNames = new HashTable<>();        // lower-case -> display name
    private final HashTable<String, DynamicArray<Book>> authorIndex = new HashTable<>(); // word -> books

    // Sort cache: each sorted list is kept until a book changes (bookVersion moves on).
    private final DynamicArray<Book>[] sortCache = newCacheArray();
    private final int[] sortCacheVersion = new int[SortField.values().length];

    private LocalDate today;
    private int nextTransactionId = 1;
    private long snapshotSeq = 0; // which snapshot the journal belongs to (see DataStore)

    // Change counters: a screen can redraw only the data whose counter moved
    // (ready for the planned v2 GUI; the console does not need them).
    private int bookVersion = 1;      // a book added, edited, deleted, or its copy counts changed
    private int borrowerVersion = 1;  // a borrower added, or their number of loans changed
    private int loanVersion = 1;      // a loan started or ended, or the date moved
    private int cartVersion = 1;      // the reshelving cart changed

    // Operations not yet written to disk (one line each, appended to the journal).
    private final DynamicArray<String> pendingOps = new DynamicArray<>();

    @SuppressWarnings("unchecked")
    private static DynamicArray<Book>[] newCacheArray() {
        return (DynamicArray<Book>[]) new DynamicArray[SortField.values().length];
    }

    public Library(LocalDate today) {
        this.today = today;
    }

    // =====================================================================
    // BOOKS: add / edit / delete / undo
    // =====================================================================

    public Book addBook(String isbn, String title, String author, String category, int year, int copies) {
        isbn = requireCode(isbn, "ISBN");
        title = requireText(title, "Title");
        author = requireText(author, "Author");
        category = requireText(category, "Category");
        validateYear(year);
        if (copies < 1) throw new LibraryException("A book needs at least 1 copy.");
        if (copies > MAX_COPIES) throw new LibraryException("A book can have at most " + MAX_COPIES + " copies.");
        if (booksByIsbn.containsKey(isbn)) {
            throw new LibraryException("A book with ISBN " + isbn + " already exists.");
        }
        Book book = new Book(isbn, title, author, category, year, copies);
        insertBook(book);
        undoStack.push(new UndoAction(UndoAction.Type.ADD, book.copy(), null));
        bookVersion++;
        log("ADDBOOK", isbn, title, author, category, year, copies);
        return book;
    }

    /**
     * Edits a book. Pass null for any field that should stay the same
     * (or -1 for year / totalCopies).
     */
    public Book editBook(String isbn, String title, String author, String category, int year, int totalCopies) {
        Book book = requireBook(isbn);
        Book before = book.copy();

        if (title != null) title = requireText(title, "Title");
        if (author != null) author = requireText(author, "Author");
        if (category != null) category = requireText(category, "Category");
        if (year != -1) validateYear(year);
        if (totalCopies > MAX_COPIES) throw new LibraryException("A book can have at most " + MAX_COPIES + " copies.");
        if (totalCopies != -1) {
            int outOfShelf = book.onLoan() + book.getInReshelving();
            if (totalCopies < Math.max(1, outOfShelf)) {
                throw new LibraryException("Total copies must be at least " + Math.max(1, outOfShelf)
                        + " (" + outOfShelf + " copies are on loan or in the reshelving cart).");
            }
        }

        unindexBook(book); // title, category and author are index keys, so re-index
        if (title != null) book.setTitle(title);
        if (author != null) book.setAuthor(author);
        if (category != null) book.setCategory(category);
        if (year != -1) book.setYear(year);
        if (totalCopies != -1) book.setTotalCopies(totalCopies);
        indexBook(book);

        undoStack.push(new UndoAction(UndoAction.Type.EDIT, before, null));
        bookVersion++;
        log("EDIT", book.getIsbn(), title, author, category, year, totalCopies);
        return book;
    }

    public Book deleteBook(String isbn) {
        Book book = requireBook(isbn);
        if (book.onLoan() > 0 || book.getInReshelving() > 0) {
            throw new LibraryException("Cannot delete: " + book.onLoan() + " copies on loan, "
                    + book.getInReshelving() + " in the reshelving cart.");
        }
        DynamicArray<String> neighbours = removeBookInternal(book);
        undoStack.push(new UndoAction(UndoAction.Type.DELETE, book.copy(), neighbours));
        bookVersion++;
        log("DELETE", book.getIsbn());
        return book;
    }

    /** Undoes the most recent add / edit / delete (Stack: last in, first out). */
    public String undo() {
        if (undoStack.isEmpty()) throw new LibraryException("Nothing to undo.");
        UndoAction action = undoStack.pop();
        Book snapshot = action.snapshot();
        try {
            String message = undoAction(action, snapshot);
            bookVersion++;
            log("UNDO");
            return message;
        } catch (LibraryException problem) {
            undoStack.push(action); // could not undo: keep it on the stack
            throw problem;
        }
    }

    private String undoAction(UndoAction action, Book snapshot) {
        {
            switch (action.type()) {
                case ADD -> {
                    Book book = requireBook(snapshot.getIsbn());
                    if (book.onLoan() > 0 || book.getInReshelving() > 0) {
                        throw new LibraryException("Cannot undo the add: copies of this book are now on loan.");
                    }
                    removeBookInternal(book);
                    return "Undid ADD: removed \"" + snapshot.getTitle() + "\".";
                }
                case DELETE -> {
                    if (booksByIsbn.containsKey(snapshot.getIsbn())) {
                        throw new LibraryException("Cannot undo the delete: ISBN " + snapshot.getIsbn() + " is in use again.");
                    }
                    insertBook(snapshot.copy());
                    for (String other : action.neighbours()) {
                        if (booksByIsbn.containsKey(other)) coBorrowGraph.addEdge(snapshot.getIsbn(), other);
                    }
                    return "Undid DELETE: restored \"" + snapshot.getTitle() + "\".";
                }
                case EDIT -> {
                    Book book = requireBook(snapshot.getIsbn());
                    int outOfShelf = book.onLoan() + book.getInReshelving();
                    if (snapshot.getTotalCopies() < outOfShelf) {
                        throw new LibraryException("Cannot undo the edit: more copies are on loan now than the old total.");
                    }
                    unindexBook(book);
                    book.setTitle(snapshot.getTitle());
                    book.setAuthor(snapshot.getAuthor());
                    book.setCategory(snapshot.getCategory());
                    book.setYear(snapshot.getYear());
                    book.setTotalCopies(snapshot.getTotalCopies());
                    indexBook(book);
                    return "Undid EDIT: \"" + book.getTitle() + "\" is back to its previous details.";
                }
                default -> throw new IllegalStateException();
            }
        }
    }

    public int undoCount() {
        return undoStack.size();
    }

    /** Puts a book into every index. */
    private void insertBook(Book book) {
        booksByIsbn.put(book.getIsbn(), book);
        indexBook(book);
        catalogPos.put(book.getIsbn(), catalog.size());
        catalog.add(book);
        coBorrowGraph.addVertex(book.getIsbn());
    }

    /**
     * Removes a book from the catalog array in O(1): the last book is moved
     * into the empty slot, so nothing has to shift. The catalog's order does
     * not matter (sorted views come from the AVL tree or merge sort), so
     * moving the last book is safe.
     */
    private void removeFromCatalog(Book book) {
        int slot = catalogPos.remove(book.getIsbn());
        Book last = catalog.removeLast();
        if (last != book) {
            catalog.set(slot, last);
            catalogPos.put(last.getIsbn(), slot);
        }
    }

    /** Adds a book to the indexes keyed by its title, category and author. */
    private void indexBook(Book book) {
        titleIndex.insert(book.titleKey(), book);

        String categoryKey = book.getCategory().toLowerCase(Locale.ROOT);
        AVLTree<Book> tree = categoryIndex.get(categoryKey);
        if (tree == null) {
            tree = new AVLTree<>();
            categoryIndex.put(categoryKey, tree);
            categoryNames.put(categoryKey, book.getCategory());
        }
        tree.insert(book.titleKey(), book);

        for (String word : authorWords(book.getAuthor())) {
            DynamicArray<Book> list = authorIndex.get(word);
            if (list == null) {
                list = new DynamicArray<>(2);
                authorIndex.put(word, list);
            }
            list.add(book);
        }
    }

    /** Removes a book from those indexes (before a key field changes, or on delete). */
    private void unindexBook(Book book) {
        titleIndex.delete(book.titleKey());

        String categoryKey = book.getCategory().toLowerCase(Locale.ROOT);
        AVLTree<Book> tree = categoryIndex.get(categoryKey);
        if (tree != null) {
            tree.delete(book.titleKey());
            if (tree.size() == 0) {
                categoryIndex.remove(categoryKey);
                categoryNames.remove(categoryKey);
            }
        }

        for (String word : authorWords(book.getAuthor())) {
            DynamicArray<Book> list = authorIndex.get(word);
            if (list != null) {
                list.remove(book);
                if (list.isEmpty()) authorIndex.remove(word);
            }
        }
    }

    /** The distinct lower-case words of an author's name ("J.R.R. Tolkien" -> j, r, tolkien). */
    private static DynamicArray<String> authorWords(String author) {
        DynamicArray<String> out = new DynamicArray<>();
        for (String word : author.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) { // letters and digits of any language
            if (!word.isEmpty() && !out.contains(word)) out.add(word);
        }
        return out;
    }

    /** Takes a book out of every index; returns its graph neighbours. */
    private DynamicArray<String> removeBookInternal(Book book) {
        booksByIsbn.remove(book.getIsbn());
        unindexBook(book);
        removeFromCatalog(book);
        DynamicArray<String> neighbours = coBorrowGraph.neighbours(book.getIsbn());
        coBorrowGraph.removeVertex(book.getIsbn());
        return neighbours;
    }

    // =====================================================================
    // SEARCH & SORT
    // =====================================================================

    /** Hash table lookup: O(1). */
    public Book findByIsbn(String isbn) {
        return isbn == null ? null : booksByIsbn.get(isbn.trim());
    }

    /** AVL prefix search: every title that starts with the text, alphabetical. */
    public DynamicArray<Book> searchByTitle(String text) {
        String prefix = clip(text).toLowerCase(Locale.ROOT);
        if (prefix.isEmpty()) return titleIndex.inOrder();
        return titleIndex.prefixSearch(prefix);
    }

    /**
     * "Did you mean?" using edit distance (dynamic programming).
     * Compares the query with the start of each title (users often type only
     * part of a title) and returns the closest few within a tolerance.
     */
    public DynamicArray<Suggestion> suggestTitles(String query, int max) {
        String typedQuery = clip(query).toLowerCase(Locale.ROOT); // clipped: the work grows with the query length
        DynamicArray<Suggestion> candidates = new DynamicArray<>();
        if (typedQuery.isEmpty()) return candidates;
        int tolerance = Math.max(1, typedQuery.length() / 4);

        for (Book book : catalog) {
            // One bounded DP run per title: it covers the whole title and every
            // prefix about as long as the query, and gives up early once the
            // title is clearly too far away.
            int best = EditDistance.prefixDistanceWithin(typedQuery, book.getTitle().toLowerCase(Locale.ROOT), tolerance);
            if (best <= tolerance) candidates.add(new Suggestion(book, best));
        }
        DynamicArray<Suggestion> sorted = MergeSort.sort(candidates, Comparator.comparingInt(Suggestion::distance));
        DynamicArray<Suggestion> top = new DynamicArray<>();
        for (int i = 0; i < sorted.size() && i < max; i++) top.add(sorted.get(i));
        return top;
    }

    /**
     * Author search.
     * Fast path: if the text contains a whole word of an author's name
     * ("orwell"), the author index (a hash table from word to books) gives the
     * candidates in O(1), and only those are checked.
     * Fallback: for part of a word ("orw"), or when the fast path finds nothing
     * ("ing tolk" for "King Tolkien"), every book is checked once (linear
     * search, O(n)). So the index is only a shortcut; it never hides a match
     * that the scan would find when the shortcut comes back empty.
     */
    public DynamicArray<Book> searchByAuthor(String text) {
        String needle = clip(text).toLowerCase(Locale.ROOT);
        DynamicArray<Book> out = new DynamicArray<>();
        if (needle.isEmpty()) return out;

        DynamicArray<Book> candidates = null;
        for (String word : authorWords(needle)) {
            DynamicArray<Book> list = authorIndex.get(word);
            if (list != null && (candidates == null || list.size() < candidates.size())) {
                candidates = list; // the smallest matching list is enough to check
            }
        }
        if (candidates != null) {
            for (Book book : candidates) {
                if (book.getAuthor().toLowerCase(Locale.ROOT).contains(needle)) out.add(book);
            }
        }
        if (out.isEmpty()) { // nothing from the index: scan every book
            for (Book book : catalog) {
                if (book.getAuthor().toLowerCase(Locale.ROOT).contains(needle)) out.add(book);
            }
        }
        return MergeSort.sort(out, byTitle());
    }

    /**
     * All books in one category, alphabetical by title.
     * The category index (hash table -> AVL tree) finds the category in O(1)
     * and lists its k books in order in O(k), without looking at other books.
     */
    public DynamicArray<Book> booksInCategory(String category) {
        AVLTree<Book> tree = categoryIndex.get(clip(category).toLowerCase(Locale.ROOT));
        return tree == null ? new DynamicArray<>() : tree.inOrder();
    }

    /** Distinct category names, alphabetical (straight from the category index). */
    public DynamicArray<String> categories() {
        return MergeSort.sort(categoryNames.values(), String.CASE_INSENSITIVE_ORDER);
    }

    /**
     * The whole catalog in the chosen order.
     * TITLE uses the AVL tree's in-order traversal (already sorted, O(n)).
     * Everything else uses merge sort (O(n log n)). For CATEGORY we start from
     * the title-sorted list; merge sort is stable, so titles stay
     * alphabetical inside each category.
     */
    public DynamicArray<Book> sortedCatalog(SortField field) {
        int fieldIndex = field.ordinal();
        if (sortCache[fieldIndex] == null || sortCacheVersion[fieldIndex] != bookVersion) {
            sortCache[fieldIndex] = sortNow(field);     // books changed since last time: sort again
            sortCacheVersion[fieldIndex] = bookVersion;
        }
        return sortCache[fieldIndex].copy();            // unchanged: reuse the last sorted list
    }

    private DynamicArray<Book> sortNow(SortField field) {
        DynamicArray<Book> byTitle = titleIndex.inOrder();
        return switch (field) {
            case TITLE -> byTitle;
            case AUTHOR -> MergeSort.sort(byTitle,
                    Comparator.comparing((Book book) -> book.getAuthor().toLowerCase(Locale.ROOT)));
            case YEAR -> MergeSort.sort(byTitle, Comparator.comparingInt(Book::getYear));
            case CATEGORY -> MergeSort.sort(byTitle,
                    Comparator.comparing((Book book) -> book.getCategory().toLowerCase(Locale.ROOT)));
            case AVAILABILITY -> MergeSort.sort(byTitle,
                    Comparator.comparingInt(Book::getAvailableCopies).reversed());
        };
    }

    private static Comparator<Book> byTitle() {
        return Comparator.comparing((Book book) -> book.getTitle().toLowerCase(Locale.ROOT));
    }

    // =====================================================================
    // BORROWERS
    // =====================================================================

    public Borrower addBorrower(String id, String name, String contact) {
        id = requireCode(id, "Borrower ID");
        name = requireText(name, "Name");
        contact = (contact == null || contact.isBlank()) ? "-" : requireText(contact, "Contact");
        if (borrowers.containsKey(id)) throw new LibraryException("Borrower ID " + id + " is already taken.");
        Borrower borrower = new Borrower(id, name, contact);
        borrowers.put(id, borrower);
        borrowerVersion++;
        log("ADDBORROWER", id, name, contact);
        return borrower;
    }

    public Borrower findBorrower(String id) {
        return id == null ? null : borrowers.get(id.trim());
    }

    public DynamicArray<Borrower> borrowersByName() {
        return MergeSort.sort(borrowers.values(),
                Comparator.comparing((Borrower borrower) -> borrower.getName().toLowerCase(Locale.ROOT)));
    }

    // =====================================================================
    // BORROW / RETURN / RESHELVE
    // =====================================================================

    public Transaction borrow(String borrowerId, String isbn) {
        Borrower borrower = requireBorrower(borrowerId);
        Book book = requireBook(isbn);

        if (book.getAvailableCopies() <= 0) {
            throw new LibraryException("No copies of \"" + book.getTitle() + "\" are on the shelf right now.");
        }
        if (borrower.getActiveLoans() >= Borrower.MAX_ACTIVE_LOANS) {
            throw new LibraryException(borrower.getName() + " already has the maximum of "
                    + Borrower.MAX_ACTIVE_LOANS + " books.");
        }
        // Only the loans still out are checked (at most 3), not the whole history.
        for (Transaction loan : borrower.activeLoans()) {
            if (loan.isOverdue(today)) {
                throw new LibraryException(borrower.getName() + " has an overdue book. Return it first.");
            }
        }
        if (borrower.activeLoanFor(book.getIsbn()) != null) {
            throw new LibraryException(borrower.getName() + " already has a copy of this book.");
        }

        Transaction loan = new Transaction(nextTransactionId++, book.getIsbn(), borrower.getId(),
                today, today.plusDays(Transaction.LOAN_DAYS));
        recordLoan(borrower, loan);
        book.checkOutOne();
        bookVersion++;
        borrowerVersion++;
        loanVersion++;
        log("BORROW", borrower.getId(), book.getIsbn());
        return loan;
    }

    /** Shared by borrow() and loading saved data. */
    private void recordLoan(Borrower borrower, Transaction loan) {
        // Graph: link this book with every other book this borrower has borrowed.
        for (Transaction past : borrower.getHistory()) {
            if (booksByIsbn.containsKey(past.getIsbn()) && booksByIsbn.containsKey(loan.getIsbn())) {
                coBorrowGraph.addEdge(past.getIsbn(), loan.getIsbn());
            }
        }
        transactionLog.add(loan);              // array, stays in time order
        borrower.getHistory().addLast(loan);   // linked list, O(1) append
        if (loan.isActive()) {
            dueHeap.insert(loan);              // heap, ordered by due date
            borrower.addActiveLoan(loan);      // hash table of loans still out
        }
    }

    public Transaction returnBook(String borrowerId, String isbn) {
        Borrower borrower = requireBorrower(borrowerId);
        String code = isbn == null ? "" : isbn.trim();
        Transaction loan = borrower.activeLoanFor(code); // O(1), no history walk
        if (loan == null) {
            throw new LibraryException(borrower.getName() + " has no active loan for ISBN " + code + ".");
        }
        loan.markReturned(today);
        borrower.removeActiveLoan(loan);
        dueHeap.remove(loan);          // indexed heap: O(log n), removed right away
        Book book = requireBook(code);
        book.returnOneToCart();
        reshelvingCart.enqueue(book);  // available again only once reshelved
        bookVersion++;
        borrowerVersion++;
        loanVersion++;
        cartVersion++;
        log("RETURN", borrower.getId(), code);
        return loan;
    }

    /** Reshelves up to n books from the cart, first returned first. */
    public DynamicArray<Book> reshelve(int howMany) {
        DynamicArray<Book> reshelved = new DynamicArray<>();
        while (howMany-- > 0 && !reshelvingCart.isEmpty()) {
            Book book = reshelvingCart.dequeue();
            book.reshelveOne();
            reshelved.add(book);
        }
        if (!reshelved.isEmpty()) {
            bookVersion++;
            cartVersion++;
            log("RESHELVE", reshelved.size());
        }
        return reshelved;
    }

    public DynamicArray<Book> cartContents() {
        DynamicArray<Book> out = new DynamicArray<>();
        for (Book book : reshelvingCart) out.add(book);
        return out;
    }

    // =====================================================================
    // REPORTS
    // =====================================================================

    /**
     * Loans past their due date, most overdue first.
     * Reads the heap in order WITHOUT copying or changing it, and stops at the
     * first loan whose due date has not passed: every loan after it is due later.
     * Cost: O(k log k) for k overdue loans, instead of copying all T loans first.
     */
    public DynamicArray<Transaction> overdueLoans() {
        // The heap holds only active loans (returned ones are removed at once).
        return dueHeap.smallestWhile(loan -> today.isAfter(loan.getDueDate()));
    }

    /** Every active loan, earliest due date first. */
    public DynamicArray<Transaction> activeLoansByDueDate() {
        return dueHeap.smallestWhile(loan -> true);
    }

    /** Borrowing records with borrowDate in [from, to], using binary search. */
    public DynamicArray<Transaction> transactionsBetween(LocalDate from, LocalDate to) {
        DynamicArray<Transaction> out = new DynamicArray<>();
        int start = BinarySearch.lowerBound(transactionLog, loan -> loan.getBorrowDate().isBefore(from));
        for (int i = start; i < transactionLog.size(); i++) {
            Transaction loan = transactionLog.get(i);
            if (loan.getBorrowDate().isAfter(to)) break; // log is sorted, so we can stop
            out.add(loan);
        }
        return out;
    }

    /** Books linked through shared borrowers, nearest first (BFS, up to 2 steps). */
    public DynamicArray<Graph.Visit<String>> recommendations(String isbn) {
        Book book = requireBook(isbn);
        return coBorrowGraph.bfs(book.getIsbn(), 2);
    }

    // =====================================================================
    // CLOCK (lets the demo move time forward to show due dates and fines)
    // =====================================================================

    public LocalDate getToday() {
        return today;
    }

    public void advanceDays(int days) {
        if (days < 1) throw new LibraryException("Enter at least 1 day.");
        if (days > MAX_ADVANCE_DAYS) throw new LibraryException("Enter at most " + MAX_ADVANCE_DAYS + " days at a time.");
        today = today.plusDays(days);
        loanVersion++; // due dates and overdue status depend on today
        log("ADVANCE", days);
    }

    // =====================================================================
    // Access for saving
    // =====================================================================

    public DynamicArray<Book> allBooks() {
        return catalog.copy();
    }

    public DynamicArray<Transaction> allTransactions() {
        return transactionLog.copy();
    }

    /** True when there are operations not yet written to disk. */
    public boolean hasUnsavedChanges() {
        return !pendingOps.isEmpty();
    }

    /** Returns the operations not yet written to disk and forgets them (DataStore appends them). */
    public DynamicArray<String> drainOps() {
        DynamicArray<String> ops = pendingOps.copy();
        pendingOps.clear();
        return ops;
    }

    /** Called by DataStore after a full save: nothing is pending any more. */
    public void markSaved() {
        pendingOps.clear();
    }

    public int getBookVersion() { return bookVersion; }
    public int getBorrowerVersion() { return borrowerVersion; }
    public int getLoanVersion() { return loanVersion; }
    public int getCartVersion() { return cartVersion; }

    /** Records one operation as a pipe-separated line, e.g. BORROW|2023-00101|9780451524935. */
    private void log(String operation, Object... fields) {
        StringBuilder line = new StringBuilder(operation);
        for (Object field : fields) line.append('|').append(field == null ? "" : field);
        pendingOps.add(line.toString());
    }

    public int getNextTransactionId() {
        return nextTransactionId;
    }

    long getSnapshotSeq() { return snapshotSeq; }

    void setSnapshotSeq(long seq) { this.snapshotSeq = seq; }

    /**
     * Checks that loaded data agrees with itself: every copy count is sensible,
     * each book's copies on loan match its open loans, and the reshelving cart
     * matches the books' cart counts. Run after loading, so a damaged or
     * hand-edited save is refused instead of silently producing wrong totals.
     */
    void verifyIntegrity() {
        HashTable<String, Integer> openLoans = new HashTable<>();
        for (Transaction loan : transactionLog) {
            if (loan.getFine() < 0) throw new LibraryException("Saved data is damaged: negative fine on loan " + loan.getId() + ".");
            if (loan.isActive()) {
                Integer openCount = openLoans.get(loan.getIsbn());
                openLoans.put(loan.getIsbn(), openCount == null ? 1 : openCount + 1);
            }
        }
        int cartTotal = 0;
        for (Book book : catalog) {
            if (book.getTotalCopies() < 1 || book.getAvailableCopies() < 0 || book.getInReshelving() < 0 || book.onLoan() < 0) {
                throw new LibraryException("Saved data is damaged: bad copy counts for ISBN " + book.getIsbn() + ".");
            }
            Integer open = openLoans.get(book.getIsbn());
            if ((open == null ? 0 : open) != book.onLoan()) {
                throw new LibraryException("Saved data is damaged: loans do not match the copies out for ISBN " + book.getIsbn() + ".");
            }
            cartTotal += book.getInReshelving();
        }
        if (cartTotal != reshelvingCart.size()) {
            throw new LibraryException("Saved data is damaged: the reshelving cart does not match the books.");
        }
    }

    /** Clears undo history (used after loading or seeding data). */
    public void clearUndo() {
        while (!undoStack.isEmpty()) undoStack.pop();
    }

    // ---- loading (used by DataStore; skips validation and undo)

    void loadBook(Book book) {
        if (booksByIsbn.containsKey(book.getIsbn())) {
            throw new LibraryException("Saved data is damaged: ISBN " + book.getIsbn() + " appears twice.");
        }
        insertBook(book);
    }

    void loadCartEntry(String isbn) {
        Book book = booksByIsbn.get(isbn);
        if (book != null) reshelvingCart.enqueue(book);
    }

    void loadBorrower(Borrower borrower) {
        if (borrowers.containsKey(borrower.getId())) {
            throw new LibraryException("Saved data is damaged: borrower " + borrower.getId() + " appears twice.");
        }
        borrowers.put(borrower.getId(), borrower);
    }

    void loadTransaction(Transaction loan) {
        Borrower borrower = borrowers.get(loan.getBorrowerId());
        if (borrower != null) recordLoan(borrower, loan);
    }

    void loadClock(LocalDate date, int nextId) {
        this.today = date;
        this.nextTransactionId = nextId;
    }

    // ---- helpers

    private Book requireBook(String isbn) {
        Book book = findByIsbn(isbn);
        if (book == null) throw new LibraryException("No book with ISBN " + isbn + ".");
        return book;
    }

    private Borrower requireBorrower(String id) {
        Borrower borrower = findBorrower(id);
        if (borrower == null) throw new LibraryException("No borrower with ID " + id + ".");
        return borrower;
    }

    /** Text field: not blank, at most MAX_TEXT characters, no '|' (the file separator) and no control characters. */
    private static String requireText(String text, String field) {
        if (text == null || text.isBlank()) throw new LibraryException(field + " cannot be empty.");
        if (text.contains("|")) throw new LibraryException(field + " cannot contain the '|' character.");
        text = text.trim();
        if (text.length() > MAX_TEXT) throw new LibraryException(field + " is too long (at most " + MAX_TEXT + " characters).");
        for (int i = 0; i < text.length(); i++) {
            if (Character.isISOControl(text.charAt(i))) {
                throw new LibraryException(field + " cannot contain control characters.");
            }
        }
        return text;
    }

    /** An ISBN or borrower ID: letters, digits and '-' only, at most MAX_CODE characters. */
    private static String requireCode(String text, String field) {
        if (text == null || text.isBlank()) throw new LibraryException(field + " cannot be empty.");
        text = text.trim();
        if (text.length() > MAX_CODE) throw new LibraryException(field + " is too long (at most " + MAX_CODE + " characters).");
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            boolean isAllowed = (character >= '0' && character <= '9') || (character >= 'a' && character <= 'z') || (character >= 'A' && character <= 'Z') || character == '-';
            if (!isAllowed) throw new LibraryException(field + " can only contain letters, digits and '-'.");
        }
        return text;
    }

    /** Trims a search text and cuts it to MAX_TEXT characters, so a huge paste cannot make a search slow. */
    private static String clip(String text) {
        if (text == null) return "";
        text = text.trim();
        return text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text;
    }

    private void validateYear(int year) {
        if (year < 1000 || year > today.getYear()) {
            throw new LibraryException("Year must be between 1000 and " + today.getYear() + ".");
        }
    }
}
