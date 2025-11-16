package com.library.service;

import java.sql.SQLException;
import java.util.List;

import com.library.entity.Book;
import com.library.entity.DeletedBook;
import com.library.repository.BookRepository;

public class BookService {
    private final BookRepository bookRepository;
    
    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public List<Book> getAllBooks() throws SQLException {
        return bookRepository.findAll();
    }

    public Book addBook(Book book) throws SQLException {
        return bookRepository.save(book);
    }

    public void deleteBook(Long id) throws SQLException {
        bookRepository.delete(id);
    }

    public Book issueBook(Long id, String issuedTo, String issuedDate) throws SQLException {
        Book book = bookRepository.findById(id);
        if (book == null) throw new RuntimeException("Book not found with ID: " + id);
        book.setIssued(true);
        book.setIssuedTo(issuedTo);
        book.setIssuedDate(issuedDate);
        return bookRepository.save(book);
    }

    public Book returnBook(Long id, String returnDate, double penalty) throws SQLException {
        Book book = bookRepository.findById(id);
        if (book == null) throw new RuntimeException("Book not found with ID: " + id);
        book.setIssued(false);
        book.setReturnDate(returnDate);
        book.setPenalty(penalty);
        return bookRepository.save(book);
    }

    public Book getBookById(Long id) throws SQLException {
        return bookRepository.findById(id);
    }

    public Book updateBook(Book book) throws SQLException {
        Book existingBook = bookRepository.findById(book.getId());
        if (existingBook == null) {
            throw new RuntimeException("Book not found with ID: " + book.getId());
        }
        return bookRepository.save(book);
    }

    public List<DeletedBook> getAllDeletedBooks() throws SQLException {
        // Debug: Check count first
        int count = bookRepository.countDeletedBooks();
        System.out.println("Service: About to fetch " + count + " deleted books");
        
        return bookRepository.findAllDeleted();
    }

    public void removeDuplicates() throws SQLException {
        bookRepository.deleteDuplicateBooks();
        bookRepository.deleteDuplicateDeletedBooks();
    }

    public void debugDatabaseState() throws SQLException {
        bookRepository.debugDatabaseState();
    }

    public void clearAllData() throws SQLException {
        bookRepository.clearAllBooks();
        bookRepository.clearAllDeletedBooks();
    }

    public List<Book> addRandomBooks(int count) throws SQLException {
        return bookRepository.addRandomBooks(count);
    }
}








