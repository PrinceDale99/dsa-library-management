package lms.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** One borrowing record: a borrower took one copy of a book. */
public class Transaction {
    public static final int LOAN_DAYS = 14;
    public static final int FINE_PER_DAY = 5; // pesos per day late

    private final int id;
    private final String isbn;
    private final String borrowerId;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private LocalDate returnDate; // null while the book is still out
    private int fine;

    public Transaction(int id, String isbn, String borrowerId, LocalDate borrowDate, LocalDate dueDate) {
        this.id = id;
        this.isbn = isbn;
        this.borrowerId = borrowerId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
    }

    public boolean isActive() {
        return returnDate == null;
    }

    public boolean isOverdue(LocalDate today) {
        return isActive() && today.isAfter(dueDate);
    }

    public long daysLate(LocalDate asOf) {
        long days = ChronoUnit.DAYS.between(dueDate, asOf);
        return Math.max(0, days);
    }

    /** Marks the loan returned and computes the late fine. */
    public void markReturned(LocalDate date) {
        this.returnDate = date;
        this.fine = (int) daysLate(date) * FINE_PER_DAY;
    }

    public int getId() { return id; }
    public String getIsbn() { return isbn; }
    public String getBorrowerId() { return borrowerId; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public int getFine() { return fine; }

    /** Used only when loading saved data. */
    public void restoreReturn(LocalDate returnDate, int fine) {
        this.returnDate = returnDate;
        this.fine = fine;
    }
}
