package com.library;    

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import com.library.controller.BookController;
import com.library.repository.BookRepository;
import com.library.service.BookService;

public class Main {
    public static void main(String[] args) {
        try {
            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // Database connection
            Connection conn = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/librarydb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC", 
                "root",                   
                "Thanu@1234"    
            );
            
            // Create database and table if not exists
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE DATABASE IF NOT EXISTS librarydb");
                stmt.execute("USE librarydb");
                
                stmt.execute(
                    "CREATE TABLE IF NOT EXISTS Book (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                    "title VARCHAR(255) NOT NULL, " +
                    "author VARCHAR(255) NOT NULL, " +
                    "category VARCHAR(255) NOT NULL, " +
                    "issued BOOLEAN DEFAULT FALSE, " +
                    "issuedTo VARCHAR(255), " +
                    "issuedDate VARCHAR(255), " +
                    "returnDate VARCHAR(255), " +
                    "penalty DOUBLE DEFAULT 0.0)"
                );

                stmt.execute(
                    "CREATE TABLE IF NOT EXISTS DeletedBook (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                    "originalId BIGINT, " +
                    "title VARCHAR(255) NOT NULL, " +
                    "author VARCHAR(255) NOT NULL, " +
                    "category VARCHAR(255) NOT NULL, " +
                    "deletedDate VARCHAR(255), " +
                    "deletedBy VARCHAR(255))"
                );
            }
            
            // Initialize application layers
            BookRepository repo = new BookRepository(conn);
            BookService service = new BookService(repo);
            BookController controller = new BookController(service);
            
            // Start the HTTP server
            controller.startServer();
            System.out.println("Server started on port 8080");
            System.out.println("Database connected successfully!");
            System.out.println("Access the application at: http://localhost:8080");
            
        } catch (ClassNotFoundException | SQLException | IOException e) {
            System.err.println("Error starting application: " + e.getMessage());
            System.err.println("Stack trace:");
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
