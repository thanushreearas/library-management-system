package com.library.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;  
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.library.entity.Book;
import com.library.entity.DeletedBook;

public class BookRepository {
    private final Connection connection;

    public BookRepository(Connection connection) {
        this.connection = connection;
    }

    public List<Book> findAll() throws SQLException {
        List<Book> books = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM Book")) {
            while (rs.next()) {
                books.add(mapRowToBook(rs));
            }
        }
        return books;
    }

    public Book save(Book book) throws SQLException {
        if (book.getId() == null) {
            try (PreparedStatement stmt = connection.prepareStatement(
                "INSERT INTO Book (title, author, category, issued, issuedTo, issuedDate, returnDate, penalty) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, book.getTitle());
                stmt.setString(2, book.getAuthor());
                stmt.setString(3, book.getCategory());
                stmt.setBoolean(4, book.isIssued());
                stmt.setString(5, book.getIssuedTo());
                stmt.setString(6, book.getIssuedDate());
                stmt.setString(7, book.getReturnDate());
                stmt.setDouble(8, book.getPenalty());
                stmt.executeUpdate();
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) book.setId(keys.getLong(1));
                }
            }
        } else {
            try (PreparedStatement stmt = connection.prepareStatement(
                "UPDATE Book SET title=?, author=?, category=?, issued=?, issuedTo=?, issuedDate=?, returnDate=?, penalty=? WHERE id=?")) {
                stmt.setString(1, book.getTitle());
                stmt.setString(2, book.getAuthor());
                stmt.setString(3, book.getCategory());
                stmt.setBoolean(4, book.isIssued());
                stmt.setString(5, book.getIssuedTo());
                stmt.setString(6, book.getIssuedDate());
                stmt.setString(7, book.getReturnDate());
                stmt.setDouble(8, book.getPenalty());
                stmt.setLong(9, book.getId());
                stmt.executeUpdate();
            }
        }
        return book;
    }

    public Book findById(Long id) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement("SELECT * FROM Book WHERE id = ?")) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToBook(rs);
                }
            }
        }
        return null;
    }

    public void delete(Long id) throws SQLException {
        System.out.println("DEBUG: Attempting to delete book with ID: " + id);
        
        // First get the book details before deleting
        Book book = findById(id);
        if (book != null) {
            System.out.println("DEBUG: Found book to delete: " + book.getTitle());
            // Save to deleted books table
            saveDeletedBook(book);
            System.out.println("DEBUG: Saved to DeletedBook table");
        } else {
            System.out.println("DEBUG: Book with ID " + id + " not found!");
        }
        
        // Then delete from main table
        try (PreparedStatement stmt = connection.prepareStatement("DELETE FROM Book WHERE id = ?")) {
            stmt.setLong(1, id);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("DEBUG: Deleted " + rowsAffected + " rows from Book table");
        }
    }

    private void saveDeletedBook(Book book) throws SQLException {
        System.out.println("DEBUG: Saving deleted book: " + book.getTitle() + " with ID: " + book.getId());
        
        try (PreparedStatement stmt = connection.prepareStatement(
            "INSERT INTO DeletedBook (originalId, title, author, category, deletedDate, deletedBy) VALUES (?, ?, ?, ?, ?, ?)")) {
            stmt.setLong(1, book.getId());
            stmt.setString(2, book.getTitle());
            stmt.setString(3, book.getAuthor());
            stmt.setString(4, book.getCategory());
            stmt.setString(5, new java.util.Date().toString());
            stmt.setString(6, "Admin");
            
            int rowsInserted = stmt.executeUpdate();
            System.out.println("DEBUG: Successfully inserted " + rowsInserted + " rows into DeletedBook table for book ID: " + book.getId());
        } catch (SQLException e) {
            System.out.println("ERROR: Failed to save deleted book with ID " + book.getId() + ": " + e.getMessage());
            throw e;
        }
    }

    public List<DeletedBook> findAllDeleted() throws SQLException {
        List<DeletedBook> deletedBooks = new ArrayList<>();
        try (Statement stmt = connection.createStatement()) {
            
            // Add debug logging
            System.out.println("DEBUG: Executing query to fetch all deleted books");
            
            ResultSet rs = stmt.executeQuery("SELECT * FROM DeletedBook ORDER BY deletedDate DESC");
            
            int count = 0;
            while (rs.next()) {
                DeletedBook book = mapRowToDeletedBook(rs);
                deletedBooks.add(book);
                count++;
                System.out.println("DEBUG: Found deleted book " + count + ": " + book.getTitle());
            }
            
            System.out.println("DEBUG: Total deleted books found: " + count);
        }
        return deletedBooks;
    }

    private DeletedBook mapRowToDeletedBook(ResultSet rs) throws SQLException {
        DeletedBook book = new DeletedBook();
        book.setId(rs.getLong("id"));
        book.setOriginalId(rs.getLong("originalId"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setCategory(rs.getString("category"));
        book.setDeletedDate(rs.getString("deletedDate"));
        book.setDeletedBy(rs.getString("deletedBy"));
        return book;
    }

    private Book mapRowToBook(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getLong("id"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setCategory(rs.getString("category"));
        book.setIssued(rs.getBoolean("issued"));
        book.setIssuedTo(rs.getString("issuedTo"));
        book.setIssuedDate(rs.getString("issuedDate"));
        book.setReturnDate(rs.getString("returnDate"));
        book.setPenalty(rs.getDouble("penalty"));
        return book;
    }

    public void deleteDuplicateBooks() throws SQLException {
        String sql = """
            DELETE b1 FROM Book b1
            INNER JOIN Book b2 
            WHERE b1.id > b2.id 
            AND b1.title = b2.title 
            AND b1.author = b2.author
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            int deletedCount = stmt.executeUpdate();
            System.out.println("Deleted " + deletedCount + " duplicate books");
        }
    }

    public void deleteDuplicateDeletedBooks() throws SQLException {
        String sql = """
            DELETE d1 FROM DeletedBook d1
            INNER JOIN DeletedBook d2 
            WHERE d1.id > d2.id 
            AND d1.originalId = d2.originalId
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            int deletedCount = stmt.executeUpdate();
            System.out.println("Deleted " + deletedCount + " duplicate deleted books");
        }
    }

    public List<Book> findDuplicateBooks() throws SQLException {
        String sql = """
            SELECT * FROM Book b1
            WHERE EXISTS (
                SELECT 1 FROM Book b2 
                WHERE b2.title = b1.title 
                AND b2.author = b1.author 
                AND b2.id != b1.id
            )
            ORDER BY title, author, id
            """;
        
        List<Book> duplicates = new ArrayList<>();
        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                duplicates.add(mapRowToBook(rs));
            }
        }
        return duplicates;
    }

    public int countDeletedBooks() throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as total FROM DeletedBook")) {
            rs.next();
            int count = rs.getInt("total");
            System.out.println("DEBUG: Total deleted books in database: " + count);
            return count;
        }
    }

    public void debugDatabaseState() throws SQLException {
        System.out.println("=== DEBUG: Current Database State ===");
        
        // Check all books
        try (Statement stmt1 = connection.createStatement();
             ResultSet rs1 = stmt1.executeQuery("SELECT id, title FROM Book ORDER BY id")) {
            System.out.println("Books in main table:");
            while (rs1.next()) {
                System.out.println("  ID: " + rs1.getLong("id") + ", Title: " + rs1.getString("title"));
            }
        }
        
        // Check all deleted books
        try (Statement stmt2 = connection.createStatement();
             ResultSet rs2 = stmt2.executeQuery("SELECT id, originalId, title FROM DeletedBook ORDER BY originalId")) {
            System.out.println("Books in deleted table:");
            while (rs2.next()) {
                System.out.println("  DeletedBook ID: " + rs2.getLong("id") + ", Original ID: " + rs2.getLong("originalId") + ", Title: " + rs2.getString("title"));
            }
        }
        
        System.out.println("=== End Database State ===");
    }

    public void clearAllBooks() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("DELETE FROM Book");
            stmt.executeUpdate("ALTER TABLE Book AUTO_INCREMENT = 1");
        }
        System.out.println("All books cleared");
    }

    public void clearAllDeletedBooks() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("DELETE FROM DeletedBook");
            stmt.executeUpdate("ALTER TABLE DeletedBook AUTO_INCREMENT = 1");
        }
        System.out.println("All deleted books cleared");
    }

    public List<Book> addRandomBooks(int count) throws SQLException {
        String[] titles = {
            "The Great Gatsby", "To Kill a Mockingbird", "1984", "Pride and Prejudice",
            "The Catcher in the Rye", "Lord of the Flies", "Animal Farm", "Brave New World",
            "The Times", "Daily News", "National Geographic", "Time Magazine",
            "Scientific American", "The Economist", "Vogue", "Sports Illustrated",
            "Harry Potter", "The Hobbit", "Dune", "Foundation"
        };
        
        String[] authors = {
            "F. Scott Fitzgerald", "Harper Lee", "George Orwell", "Jane Austen",
            "J.D. Salinger", "William Golding", "Aldous Huxley", "Ray Bradbury",
            "Editorial Team", "Various Authors", "J.K. Rowling", "J.R.R. Tolkien",
            "Frank Herbert", "Isaac Asimov", "Stephen King", "Agatha Christie"
        };
        
        String[] categories = {
            "FICTION", "NOVEL", "MAGAZINE", "NEWSPAPER", 
            "STORYBOOK", "AUTOBIOGRAPHY", "EDUCATION"
        };
        
        List<Book> addedBooks = new ArrayList<>();
        Random random = new Random();
        
        for (int i = 0; i < count; i++) {
            Book book = new Book();
            book.setTitle(titles[random.nextInt(titles.length)] + " " + (i + 1));
            book.setAuthor(authors[random.nextInt(authors.length)]);
            book.setCategory(categories[random.nextInt(categories.length)]);
            book.setIssued(random.nextBoolean());
            
            if (book.isIssued()) {
                book.setIssuedTo("User" + (random.nextInt(50) + 1));
                book.setIssuedDate("2025-01-" + String.format("%02d", random.nextInt(30) + 1));
            }
            
            Book savedBook = save(book);
            addedBooks.add(savedBook);
        }
        
        System.out.println("Added " + count + " random books");
        return addedBooks;
    }
}







