package lms.model;

import java.util.Locale;

/**
 * A book title in the library. One Book can have several physical copies.
 *
 * Copy accounting (always true):
 *   totalCopies = availableCopies + onLoan + inReshelving
 */
public class Book {
    private final String isbn;
    private String title;
    private String author;
    private String category;
    private int year;
    private int totalCopies;
    private int availableCopies;
    private int inReshelving; // returned but not yet back on the shelf

    public Book(String isbn, String title, String author, String category, int year, int totalCopies) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.category = category;
        this.year = year;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
        this.inReshelving = 0;
    }

    /** Snapshot copy, used by Undo to remember the state before a change. */
    public Book copy() {
        Book bookCopy = new Book(isbn, title, author, category, year, totalCopies);
        bookCopy.availableCopies = availableCopies;
        bookCopy.inReshelving = inReshelving;
        return bookCopy;
    }

    /** Key used in the AVL title index: lowercase title + separator + ISBN. */
    public String titleKey() {
        return title.toLowerCase(Locale.ROOT) + '\0' + isbn;
    }

    public int onLoan() {
        return totalCopies - availableCopies - inReshelving;
    }

    // ---- getters / setters

    public String getIsbn() { return isbn; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getCategory() { return category; }
    public int getYear() { return year; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }
    public int getInReshelving() { return inReshelving; }

    public void setTitle(String title) { this.title = title; }
    public void setAuthor(String author) { this.author = author; }
    public void setCategory(String category) { this.category = category; }
    public void setYear(int year) { this.year = year; }

    /** Changing total copies also changes how many are on the shelf. */
    public void setTotalCopies(int newTotal) {
        int diff = newTotal - totalCopies;
        totalCopies = newTotal;
        availableCopies += diff;
    }

    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }
    public void setInReshelving(int inReshelving) { this.inReshelving = inReshelving; }

    public void checkOutOne() { availableCopies--; }
    public void returnOneToCart() { inReshelving++; }

    public void reshelveOne() {
        inReshelving--;
        availableCopies++;
    }
}
