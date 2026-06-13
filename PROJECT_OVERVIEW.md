# SwiftRide: Cab Booking & Dispatch Web Platform
### Comprehensive Project Overview & Systems Architecture

Welcome to the **SwiftRide** system documentation. This guide explains the end-to-end design, data flow, architecture, and advanced software engineering concepts implemented in this application.

---

## 🗺️ 1. Project Architecture & Stack

SwiftRide is designed as a **decoupled, thin-client web application** structured around the **Model-View-Controller (MVC)** architectural pattern:

*   **Frontend (View):** Standard-compliant HTML5, CSS3, and JavaScript (ES6). The frontend behaves as a Single-Page Application (SPA) inside the dashboard views, fetching data asynchronously and updating the DOM dynamically without page refreshes.
*   **Backend (Controller):** Java Servlets (Servlet API 3.1) hosted on **Apache Tomcat 9.0**. Servlets process requests, coordinate business logic, and return standard JSON responses.
*   **Data Access Layer (Model):** Plane Old Java Objects (POJOs) mapping system entities combined with Data Access Objects (DAOs) executing raw SQL queries via the **Java Database Connectivity (JDBC)** API.
*   **Database:** **MySQL Server 8.0** storing relationally mapped tables with foreign key constraints.

---

## 🔄 2. Key Architecture Flows

```
[ Browser Client ]  <--- (AJAX / JSON) --->  [ Java Servlet Controllers ]  <--- (JDBC) --->  [ MySQL Database ]
        │                                                │                                         │
(JWT Auth Guard &                                 (JWTUtil Decoder &                        (Pessimistic Locks &
401 Redirect Interceptor)                        ApiResponse Serializer)                   Atomic ACID Transactions)
```

### Authentication Flow (JWT)
1.  **State Verification:** On page load, client-side JS sends an AJAX request to `/api/auth/me`.
2.  **Identity Retrieval:** `JWTUtil` parses the `jwt_auth` cookie from the HTTP request headers, cryptographically verifies the HMAC-SHA256 signature, decodes the payload, and queries the database for user profile details.
3.  **Role Protection:** The frontend checks the user's role against a routing map and blocks access (redirecting to `/login` or `access-denied.html`) if permissions are violated.
4.  **Automatic Session Expiry:** A global JS fetch interceptor wraps `window.fetch`. If any backend endpoint returns a `401 Unauthorized` status (due to token expiration or cookie deletion), the browser instantly redirects the user to the login screen.

### Request-Response Data Flow
1.  **AJAX Request:** Browser script sends a `fetch()` request (e.g. `POST /api/wallet/add` with amount parameters).
2.  **Authentication:** Servlet validates the session token and extracts the calling `User` object.
3.  **DAO Coordination:** Servlet calls a DAO method (e.g., `userDAO.addBalance()`), passing the database connection.
4.  **SQL Execution:** DAO acquires a connection from `DBConnection`, executes parameterized prepared statements, and maps the SQL `ResultSet` rows into Java object instances.
5.  **Model-Driven Serialization:** Servlet calls `ApiResponse` (or model-specific list serialization like `WalletTransaction.toJson(list)`) to convert Java objects into standardized JSON strings.
6.  **Response Delivery:** Servlet writes the JSON string to the response output stream, which Javascript parses to render dynamic table rows or balances.

---

## ⚡ 3. Advanced Systems Engineering Concepts (Viva Core)

This project implements several critical computer science and systems engineering features designed for high-concurrency and financial integrity:

### A. Algorithmic Routing (Graph Theory & Dijkstra's Algorithm)
*   **Concept:** Locations are represented as vertices and roads as weighted edges in an undirected **Adjacency Matrix** (`double[][] matrix` inside `Graph.java`).
*   **Algorithm:** When a passenger enters a pickup and dropoff point, the backend runs **Dijkstra's Algorithm** to compute the shortest distance path.
*   **Dynamic Fares:** The calculated shortest distance in kilometers is multiplied by vehicle-specific rates (Bike = Rs 7/km, Auto = Rs 10/km, Cab = Rs 12/km) to generate atomic fare pricing.

### B. Pessimistic Concurrency Control (Row Locking)
To protect the system against race conditions (e.g. duplicate requests caused by double-clicking on throttled 3G networks), we use database-level **Pessimistic Row Locking (`FOR UPDATE`)**:
*   **Wallet Overdraft Prevention:** During debit transactions, `UserDAO.deductBalance` queries the wallet balance using:
    ```sql
    SELECT balance FROM users WHERE id = ? FOR UPDATE;
    ```
    This locks the passenger's row. If another thread tries to deduct money concurrently, it is blocked until the first transaction completes, guaranteeing that balances never drop below zero.
*   **Double-Booking & Double-Acceptance Prevention:** In `RideDAO.updateRideStatus`, when a driver accepts a ride, the system locks both the driver's active assignments and the ride status:
    ```sql
    SELECT COUNT(*) FROM bookings WHERE driver_id = ? AND status IN ('ACCEPTED', 'STARTED') FOR UPDATE;
    SELECT status FROM bookings WHERE id = ? FOR UPDATE;
    ```
    This ensures (1) a driver cannot be assigned multiple active rides simultaneously, and (2) multiple drivers cannot accept the same ride (one driver locks and accepts it; subsequent threads see it is no longer pending and fail safely).

### C. Financial Transactions (ACID Compliance)
When a ride is completed, a multi-step financial transaction is executed inside a database transaction block:
1.  **Deduct Passenger Wallet:** Decrements the ride fare from the passenger's balance.
2.  **Credit Driver Wallet:** Increments the driver's balance by the same fare.
3.  **Write Audit Trail:** Inserts two transactions (DEBIT and CREDIT logs) into `wallet_transactions`.
4.  **Update Booking Status:** Updates booking status to `COMPLETED`.
*   **JDBC Transaction Management:** We disable default auto-commit via `conn.setAutoCommit(false)`. If all 4 SQL statements succeed, we call `conn.commit()`. If any step throws an `SQLException`, the entire operation is rolled back with `conn.rollback()`, ensuring money never vanishes.

### D. Asynchronous Multi-Threading (Background Scheduler)
*   **Context Listener:** `ContextListener.java` monitors when Apache Tomcat starts and stops (`ServletContextListener`).
*   **Thread Pools:** On server startup, we initialize a single-threaded background worker service (`ScheduledExecutorService`).
*   **Periodic Scanning:** Every 10 seconds, the background thread runs `RideDAO.activateDueRides` to check for future scheduled rides where `scheduled_time <= NOW()`, changing their status from `'SCHEDULED'` to `'PENDING'` to make them visible to drivers. 
*   **Memory Efficiency:** Using a thread pool prevents thread exhaustion (since spawning raw threads consumes 1MB of stack memory per thread), ensuring a fixed memory footprint.

---

## 📂 4. Project Directory Layout

```
zoho/
├── config/
│   ├── DBConnection.java       <- Database connection manager
│   └── ContextListener.java    <- Multi-threaded scheduled rides daemon
├── controller/
│   ├── AuthServlet.java        <- Signup, Login, Logout, Session validation
│   ├── BookingServlet.java      <- Ride booking, status updates, history lists
│   ├── ComplaintServlet.java    <- File complaints, view list, close complaints
│   ├── WalletServlet.java       <- Get balance, recharge wallet, view transactions ledger
│   ├── RouteServlet.java        <- Serves pickup locations list and route previews
│   └── NavigationServlet.java   <- Server-side forwarding for clean URL paths
├── dao/
│   ├── BaseDAO.java             <- Parent class providing connections
│   ├── UserDAO.java             <- User DB queries, recharges, locks, ledgering
│   ├── RideDAO.java             <- Booking insertion, updates, transaction locks
│   └── ComplaintDAO.java        <- Complaint inserts and status updates
├── exception/
│   └── UserNotFoundException.java <- Custom user query validation error
├── model/
│   ├── User.java                <- Domain model representing user profiles
│   ├── Ride.java                <- Domain model representing cab rides
│   ├── Complaint.java           <- Domain model representing passenger complaints
│   ├── WalletTransaction.java   <- DTO representing transaction history entries
│   ├── Location.java            <- DTO representing pickup coordinates
│   ├── RouteOption.java         <- DTO representing Dijkstra routing results
│   ├── Task.java                <- DTO representing tasks table records
│   └── ApiResponse.java         <- Unified success/error JSON response DTO
├── util/
│   ├── Graph.java               <- Dijkstra routing algorithm & adjacency matrix
│   ├── PasswordUtil.java        <- SHA-256 password hashing helper
│   └── JWTUtil.java             <- JWT cookie token generation & decoding
├── web/                         <- Frontend web resources directory
│   ├── WEB-INF/                 <- Tomcat private configuration folder
│   │   ├── classes/             <- Output directory for compiled class files
│   │   └── web.xml              <- Main deployment descriptor settings
│   ├── css/                     <- Stylesheet folder (Uber/Rapido style dark-theme)
│   ├── js/                      <- JavaScript client-side controllers
│   ├── login.html, signup.html  <- Authentication templates
│   ├── user-book.html           <- Passenger booking panel (Dijkstra preview)
│   ├── user-history.html        <- Passenger ride history
│   ├── user-wallet.html         <- Passenger wallet transaction ledger
│   ├── user-complaints.html     <- Passenger complaints logging panel
│   ├── driver-pending.html      <- Driver ride acceptance interface
│   ├── driver-active.html       <- Driver active ride controls (Start/Complete)
│   ├── admin.html               <- Admin operations single-page dashboard
│   └── support.html             <- Customer support complaints management panel
├── schema.sql                   <- MySQL database table creation script
├── compile.ps1                  <- CLI utility to rebuild Java source files
├── setup_tomcat.ps1             <- CLI utility to sync project build with Tomcat
└── cabapp_project.zip           <- Optimized source code package (No IDE/War bloat)
```

---

## 🛠️ 5. Rebuilding & Deploying the Project

Follow these steps to rebuild, deploy, and launch the platform:

1.  **Verify Database Connection:**
    *   Ensure MySQL Server is running on port `3306`.
    *   Database name: `cabapp`, User: `root`, Password: `root` (configured in [DBConnection.java](file:///C:/Users/varse/OneDrive/Desktop/zoho/config/DBConnection.java)).
2.  **Compile & Deploy:**
    *   Open PowerShell as Administrator.
    *   Navigate to `C:\Users\varse\OneDrive\Desktop\zoho`.
    *   Recompile the Java code:
        ```powershell
        powershell -File .\compile.ps1
        ```
    *   Deploy static assets and compiled classes to Tomcat:
        ```powershell
        powershell -File .\setup_tomcat.ps1
        ```
3.  **Start Tomcat:**
    *   In your Administrator PowerShell, navigate to the Tomcat bin directory:
        ```powershell
        cd C:\Users\varse\OneDrive\Desktop\tomcat9\apache-tomcat-9.0.98\bin
        ```
    *   Start the server:
        ```powershell
        .\startup.bat
        ```
4.  **Run the App:**
    *   Open your browser and navigate to: `http://localhost:8080/cabapp/login`
