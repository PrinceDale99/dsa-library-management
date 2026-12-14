package lms.model;

import lms.ds.DynamicArray;
import lms.ds.HashTable;
import lms.ds.SinglyLinkedList;

/** A registered library member. */
public class Borrower {
    public static final int MAX_ACTIVE_LOANS = 3;

    private final String id;
    private final String name;
    private final String contact;
    /** Every loan, oldest first (a linked list). */
    private final SinglyLinkedList<Transaction> history = new SinglyLinkedList<>();
    /**
     * Only the loans still out, ISBN -> loan (a hash table). Borrow and return
     * check this instead of walking the whole history, so they are O(1)
     * no matter how long the history grows.
     */
    private final HashTable<String, Transaction> activeByIsbn = new HashTable<>(4);

    public Borrower(String id, String name, String contact) {
        this.id = id;
        this.name = name;
        this.contact = contact;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContact() { return contact; }

    /** Borrowing history, oldest first (a linked list). */
    public SinglyLinkedList<Transaction> getHistory() { return history; }

    public int getActiveLoans() { return activeByIsbn.size(); }

    /** The active loan of this book, or null. O(1). */
    public Transaction activeLoanFor(String isbn) { return activeByIsbn.get(isbn); }

    /** The loans still out (at most MAX_ACTIVE_LOANS). */
    public DynamicArray<Transaction> activeLoans() { return activeByIsbn.values(); }

    public void addActiveLoan(Transaction loan) { activeByIsbn.put(loan.getIsbn(), loan); }

    public void removeActiveLoan(Transaction loan) { activeByIsbn.remove(loan.getIsbn()); }
}
