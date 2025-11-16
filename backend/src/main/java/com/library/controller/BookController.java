package com.library.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;          

import com.google.gson.Gson;
import com.library.entity.Book;
import com.library.entity.DeletedBook;
import com.library.service.BookService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class BookController {
    private final BookService bookService;
    private final Gson gson;

    public BookController(BookService bookService) {
        this.bookService = bookService;
        this.gson = new Gson();
    }

    public void startServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        
        // Order matters! More specific routes first
        server.createContext("/api/books/deleted", this::handleDeletedBooks);
        server.createContext("/api/books/issue/", this::handleIssueBook);
        server.createContext("/api/books/return/", this::handleReturnBook);
        server.createContext("/api/books", this::handleBooks);
        server.createContext("/api/books/remove-duplicates", exchange -> {
            try {
                handleRemoveDuplicates(exchange);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        server.createContext("/api/books/clear-all", this::handleClearAll);
        server.createContext("/api/books/add-random", this::handleAddRandomBooks);
        
        server.setExecutor(null);
        server.start();
    }

    private void handleBooks(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        // Skip if this is a deleted books request
        if (path.contains("/deleted")) {
            exchange.sendResponseHeaders(404, -1);
            return;
        }

        try {
            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("GET".equals(method)) {
                if (path.matches("/api/books/\\d+")) {
                    handleGetBookById(exchange, path);
                } else {
                    handleGetBooks(exchange);
                }
            } else if ("POST".equals(method)) {
                handleAddBook(exchange);
            } else if ("PUT".equals(method)) {
                handleUpdateBook(exchange, path);
            } else if ("DELETE".equals(method)) {
                handleDeleteBook(exchange, path);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        } catch (Exception e) {
            sendErrorResponse(exchange, e.getMessage());
        }
    }

    private void handleGetBooks(HttpExchange exchange) throws Exception {
        List<Book> books = bookService.getAllBooks();
        String response = gson.toJson(books);
        sendResponse(exchange, 200, response);
    }

    private void handleAddBook(HttpExchange exchange) throws Exception {
        String requestBody = readRequestBody(exchange);
        Book book = gson.fromJson(requestBody, Book.class);
        Book savedBook = bookService.addBook(book);
        String response = gson.toJson(savedBook);
        sendResponse(exchange, 201, response);
    }

    private void handleDeleteBook(HttpExchange exchange, String path) throws Exception {
        String[] parts = path.split("/");
        Long id = Long.parseLong(parts[parts.length - 1]);
        bookService.deleteBook(id);
        sendResponse(exchange, 200, "Book deleted successfully");
    }

    private void handleGetBookById(HttpExchange exchange, String path) throws Exception {
        String[] parts = path.split("/");
        Long id = Long.parseLong(parts[parts.length - 1]);
        Book book = bookService.getBookById(id);
        if (book == null) {
            sendErrorResponse(exchange, "Book not found");
            return;
        }
        String response = gson.toJson(book);
        sendResponse(exchange, 200, response);
    }

    private void handleUpdateBook(HttpExchange exchange, String path) throws Exception {
        String[] parts = path.split("/");
        Long id = Long.parseLong(parts[parts.length - 1]);
        String requestBody = readRequestBody(exchange);
        Book book = gson.fromJson(requestBody, Book.class);
        book.setId(id);
        Book updatedBook = bookService.updateBook(book);
        String response = gson.toJson(updatedBook);
        sendResponse(exchange, 200, response);
    }

    private void handleIssueBook(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        try {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getQuery();
            
            String[] parts = path.split("/");
            Long id = Long.parseLong(parts[parts.length - 1]);
            
            String issuedTo = getQueryParam(query, "issuedTo");
            String issuedDate = getQueryParam(query, "issuedDate");
            
            Book book = bookService.issueBook(id, issuedTo, issuedDate);
            String response = gson.toJson(book);
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendErrorResponse(exchange, e.getMessage());
        }
    }

    private void handleReturnBook(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        try {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getQuery();
            
            String[] parts = path.split("/");
            Long id = Long.parseLong(parts[parts.length - 1]);
            
            String returnDate = getQueryParam(query, "returnDate");
            double penalty = Double.parseDouble(getQueryParam(query, "penalty"));
            
            Book book = bookService.returnBook(id, returnDate, penalty);
            String response = gson.toJson(book);
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendErrorResponse(exchange, e.getMessage());
        }
    }

    private String getQueryParam(String query, String param) {
        if (query == null) return "";
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=");
            if (keyValue.length == 2 && keyValue[0].equals(param)) {
                return keyValue[1];
            }
        }
        return "";
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.sendResponseHeaders(statusCode, response.getBytes().length);
        OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }

    private void sendErrorResponse(HttpExchange exchange, String error) throws IOException {
        String response = "{\"error\":\"" + error + "\"}";
        exchange.sendResponseHeaders(500, response.getBytes().length);
        OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }

    private void handleDeletedBooks(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        try {
            if ("GET".equals(exchange.getRequestMethod())) {
                List<DeletedBook> deletedBooks = bookService.getAllDeletedBooks();
                String response = gson.toJson(deletedBooks);
                sendResponse(exchange, 200, response);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        } catch (Exception e) {
            sendErrorResponse(exchange, e.getMessage());
        }
    }

    private void handleRemoveDuplicates(HttpExchange exchange) throws Exception {
        bookService.removeDuplicates();
        sendResponse(exchange, 200, "Duplicates removed successfully");
    }

    private void handleClearAll(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        try {
            if ("POST".equals(exchange.getRequestMethod())) {
                bookService.clearAllData();
                sendResponse(exchange, 200, "All data cleared successfully");
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        } catch (Exception e) {
            sendErrorResponse(exchange, e.getMessage());
        }
    }

    private void handleAddRandomBooks(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        try {
            if ("POST".equals(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                int count = 10; // default
                if (query != null && query.contains("count=")) {
                    count = Integer.parseInt(query.split("count=")[1].split("&")[0]);
                }
                List<Book> books = bookService.addRandomBooks(count);
                String response = gson.toJson(books);
                sendResponse(exchange, 201, response);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        } catch (Exception e) {
            sendErrorResponse(exchange, e.getMessage());
        }
    }
}

















