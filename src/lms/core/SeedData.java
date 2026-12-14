package lms.core;

import java.time.LocalDate;

/**
 * Builds a demo library: sample books, borrowers and about a month of
 * borrowing activity, so every feature has data to show on first run.
 * It goes through the normal Library methods, so all the rules apply.
 */
public final class SeedData {

    private SeedData() {
    }

    public static Library create(LocalDate endDate) {
        // Start 30 days in the past and move the clock forward as we go.
        Library library = new Library(endDate.minusDays(30));

        String[][] books = {
            {"9780061120084", "To Kill a Mockingbird", "Harper Lee", "Fiction", "1960", "3"},
            {"9780451524935", "1984", "George Orwell", "Fiction", "1949", "4"},
            {"9780451526342", "Animal Farm", "George Orwell", "Fiction", "1945", "2"},
            {"9780743273565", "The Great Gatsby", "F. Scott Fitzgerald", "Fiction", "1925", "2"},
            {"9789712715570", "Noli Me Tangere", "Jose Rizal", "Filipiniana", "1887", "5"},
            {"9789712715587", "El Filibusterismo", "Jose Rizal", "Filipiniana", "1891", "4"},
            {"9789715420884", "Dekada '70", "Lualhati Bautista", "Filipiniana", "1983", "2"},
            {"9789710816514", "Ang Paboritong Libro ni Hudas", "Bob Ong", "Filipiniana", "2003", "3"},
            {"9780262033848", "Introduction to Algorithms", "Thomas H. Cormen", "Computing", "2009", "3"},
            {"9780321573513", "Algorithms", "Robert Sedgewick", "Computing", "2011", "2"},
            {"9780132350884", "Clean Code", "Robert C. Martin", "Computing", "2008", "2"},
            {"9780134685991", "Effective Java", "Joshua Bloch", "Computing", "2018", "2"},
            {"9780596009205", "Head First Java", "Kathy Sierra", "Computing", "2005", "3"},
            {"9780439708180", "Harry Potter and the Sorcerer's Stone", "J.K. Rowling", "Fantasy", "1997", "3"},
            {"9780439064873", "Harry Potter and the Chamber of Secrets", "J.K. Rowling", "Fantasy", "1999", "2"},
            {"9780547928227", "The Hobbit", "J.R.R. Tolkien", "Fantasy", "1937", "2"},
            {"9780062316097", "Sapiens", "Yuval Noah Harari", "History", "2011", "2"},
            {"9780393354324", "Guns, Germs, and Steel", "Jared Diamond", "History", "1997", "1"},
            {"9781501124020", "Grit", "Angela Duckworth", "Self-Help", "2016", "2"},
            {"9780735211292", "Atomic Habits", "James Clear", "Self-Help", "2018", "3"},
        };
        for (String[] bookRow : books) {
            library.addBook(bookRow[0], bookRow[1], bookRow[2], bookRow[3], Integer.parseInt(bookRow[4]), Integer.parseInt(bookRow[5]));
        }

        library.addBorrower("2023-00101", "Ana Santos", "ana.santos@example.com");
        library.addBorrower("2023-00102", "Ben Cruz", "0917-000-0102");
        library.addBorrower("2023-00103", "Carla Reyes", "carla.reyes@example.com");
        library.addBorrower("2023-00104", "Dan Villanueva", "0917-000-0104");
        library.addBorrower("2023-00105", "Ella Mendoza", "ella.mendoza@example.com");

        // Day 0 (30 days ago)
        library.borrow("2023-00101", "9780262033848"); // Ana: Intro to Algorithms
        library.borrow("2023-00102", "9780451524935"); // Ben: 1984
        library.borrow("2023-00103", "9789712715570"); // Carla: Noli
        library.advanceDays(3);
        library.borrow("2023-00104", "9780439708180"); // Dan: Harry Potter 1
        library.borrow("2023-00105", "9780735211292"); // Ella: Atomic Habits
        library.advanceDays(4);
        library.returnBook("2023-00102", "9780451524935");
        library.borrow("2023-00102", "9780451526342"); // Ben: Animal Farm
        library.returnBook("2023-00103", "9789712715570");
        library.borrow("2023-00103", "9789712715587"); // Carla: El Fili
        library.advanceDays(5);
        library.returnBook("2023-00101", "9780262033848");
        library.borrow("2023-00101", "9780321573513"); // Ana: Algorithms
        library.borrow("2023-00101", "9780132350884"); // Ana: Clean Code
        library.returnBook("2023-00104", "9780439708180");
        library.borrow("2023-00104", "9780439064873"); // Dan: Harry Potter 2
        library.advanceDays(4);
        library.returnBook("2023-00105", "9780735211292");
        library.borrow("2023-00105", "9781501124020"); // Ella: Grit
        library.borrow("2023-00102", "9780262033848"); // Ben: Intro to Algorithms
        library.reshelve(100);                          // staff empty the cart
        library.returnBook("2023-00103", "9789712715587");
        library.advanceDays(6);
        library.borrow("2023-00103", "9789715420884"); // Carla: Dekada '70
        library.returnBook("2023-00104", "9780439064873");
        library.borrow("2023-00104", "9780547928227"); // Dan: The Hobbit
        library.advanceDays(5);
        library.returnBook("2023-00102", "9780451526342");
        library.borrow("2023-00105", "9780134685991"); // Ella: Effective Java
        library.advanceDays(3);                         // now = endDate

        // Leaves: some loans overdue (borrowed ~18 days ago), one book in the cart.
        library.clearUndo();
        return library;
    }
}
