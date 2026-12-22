# 🛒 E-Com Web Application

A full-stack e-commerce web application built using **React (Vite)** for the frontend and **Spring Boot** for the backend.

The backend runs on **PostgreSQL** and covers products, carts and orders.

---

## 🚀 Tech Stack

### **Frontend**
- **Framework:** React JS (Vite)
- **HTTP Client:** Axios
- **State Management:** Context API
- **Styling:** CSS, HTML, JavaScript

### **Backend**
- **Framework:** Spring Boot 3.5 (Java 21), Maven
- **Database:** PostgreSQL with Flyway migrations
- **ORM:** Spring Data JPA & Hibernate
- **Tests:** JUnit 5, Mockito

---

## 📁 Project Structure

```text
E-Com/
│
├── Client/
│   └── ecom-frontend-2/
│       ├── src/
│       │   ├── components/
│       │   │   ├── Home.jsx
│       │   │   ├── Navbar.jsx
│       │   │   ├── Product.jsx
│       │   │   ├── Cart.jsx
│       │   │   ├── CheckoutPopup.jsx
│       │   │   └── AddProduct.jsx
│       │   ├── Context/
│       │   ├── App.jsx
│       │   ├── main.jsx
│       │   └── index.css
│       ├── package.json
│       └── vite.config.js
│
└── Java_Backend/
    └── ecom-proj/
        ├── README.md                            # run, deploy, endpoints
        ├── src/main/java/com/example/ecom_proj/
        │   ├── controller/  dto/  mapper/       # HTTP
        │   ├── service/                         # use cases
        │   ├── domain/      repository/         # entities and rules, persistence
        │   └── config/      exception/
        ├── src/main/resources/
        │   ├── application.properties           # your database settings
        │   └── db/migration/                    # creates the tables
        └── src/test/
```

---

## ⚙️ Setup & Installation

Follow these steps to get the project running locally.

### 1. Backend Setup (Spring Boot)

The backend should be started first so the API is available for the frontend.

**Navigate to the backend directory:**
```bash
cd Java_Backend/ecom-proj
```

**Enter your database URL, username and password** in `src/main/resources/application.properties`. The tables are created
automatically. Do not push your password to GitHub.

**Run the application:**
```bash
mvn spring-boot:run
```

- **API:** `http://localhost:8081`
- **Swagger UI:** `http://localhost:8081/swagger-ui.html`
- **Deploying and all endpoints:** [backend README](Java_Backend/ecom-proj/README.md)

<br>

### 2. Frontend Setup (React + Vite)

**Navigate to the frontend directory:**
```bash
cd Client/ecom-frontend-2
```

**Install dependencies:**
```bash
npm install
```

**Start the development server:**
```bash
npm run dev
```

- **Frontend URL:** `http://localhost:5173`

---

## 📝 Key Features
Based on the project structure, the application includes:
- **Home Page:** Product listing.
- **Product Management:** Add new products (`AddProduct.jsx`).
- **Shopping Cart:** Manage selected items (`Cart.jsx`).
- **Checkout:** Simple checkout popup (`CheckoutPopup.jsx`).

---

## ⚠️ Current Status: Work in Progress
**Note:** This is a live project currently under active development.
- The **User Interface (UI)** is functional but not yet fully polished or attractive.
- The cart, checkout and "add product" **pages** are not connected to the new backend APIs yet.
- There are no logins and no online payments.
