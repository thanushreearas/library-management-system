let allBooks = [];

async function fetchBooks() {
    try {
        const response = await fetch("http://localhost:8080/api/books");
        allBooks = await response.json();
        displayBooks(allBooks);
    } catch (error) {
        console.error("Error fetching books:", error);
    }
}

function displayBooks(books) {
    const tableBody = document.getElementById("book-table");
    tableBody.innerHTML = "";

    books.forEach(book => {
        const row = document.createElement("tr");
        row.innerHTML = `
            <td>${book.id}</td>
            <td>${book.title}</td>
            <td>${book.category}</td>
            <td>${book.author}</td>
            <td>${book.issued ? "Issued" : "Available"}</td>
            <td>
                <button onclick="toggleIssue(${book.id}, ${book.issued})">
                    ${book.issued ? "Return" : "Issue"}
                </button>
                <button onclick="deleteBook(${book.id})">Delete</button>
            </td>
        `;
        tableBody.appendChild(row);
    });
}

function filterCategory(category) {
    if (category === 'ALL') {
        displayBooks(allBooks);
    } else {
        const filtered = allBooks.filter(book => book.category === category);
        displayBooks(filtered);
    }
}

async function addBook() {
    const title = document.getElementById("title").value;
    const author = document.getElementById("author").value;
    const category = document.getElementById("category").value;

    if (!title || !author) {
        alert("Please fill in all fields");
        return;
    }

    const book = { title, author, category, issued: false };

    try {
        await fetch("http://localhost:8080/api/books", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(book)
        });
        fetchBooks();
        clearAddBookForm();
    } catch (error) {
        console.error("Error adding book:", error);
    }
}

async function deleteBook(id) {
    if (confirm("Are you sure you want to delete this book?")) {
        try {
            await fetch(`http://localhost:8080/api/books/${id}`, {
                method: "DELETE"
            });
            fetchBooks();
        } catch (error) {
            console.error("Error deleting book:", error);
        }
    }
}

function toggleIssue(id, isIssued) {
    if (isIssued) {
        returnBook(id);
    } else {
        const issuedTo = prompt("Enter the name of the person to whom the book is issued:");
        if (issuedTo) {
            const issuedDate = new Date().toISOString();
            issueBook(id, issuedTo, issuedDate);
        }
    }
}

async function issueBook(id, issuedTo, issuedDate) {
    try {
        await fetch(`http://localhost:8080/api/books/issue/${id}?issuedTo=${issuedTo}&issuedDate=${issuedDate}`, {
            method: "POST"
        });
        fetchBooks();
    } catch (error) {
        console.error("Error issuing book:", error);
    }
}

async function returnBook(id) {
    const returnDate = new Date().toISOString();
    const penalty = 0;

    try {
        await fetch(`http://localhost:8080/api/books/return/${id}?returnDate=${returnDate}&penalty=${penalty}`, {
            method: "POST"
        });
        fetchBooks();
    } catch (error) {
        console.error("Error returning book:", error);
    }
}

function clearAddBookForm() {
    document.getElementById("title").value = "";
    document.getElementById("author").value = "";
    document.getElementById("category").value = "NEWSPAPER";
}

function searchBooks() {
    const query = document.getElementById("searchInput").value.toLowerCase();
    const filteredBooks = allBooks.filter(book => 
        book.title.toLowerCase().includes(query) || 
        book.author.toLowerCase().includes(query)
    );
    displayBooks(filteredBooks);
}

// Load initial data
document.addEventListener("DOMContentLoaded", () => {
    fetchBooks();
});

