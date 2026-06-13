# 🚗 SwiftRide: Cab Booking & Dispatch Web Platform

SwiftRide is a high-performance, lightweight, vanilla Java Web Application designed for cab booking, route optimization, and dispatch management. 

Built using clean **Model-View-Controller (MVC)** patterns, this project demonstrates advanced software engineering concepts including graph-based routing, database-level pessimistic concurrency control, and custom token-based session verification.

---

## ⚡ Key System Features

*   **📍 Algorithmic Pathfinding (Dijkstra's Algorithm):** Locations are modeled as a weighted graph (adjacency matrix). The system executes Dijkstra's algorithm to compute the shortest route dynamically, adjusting the booking fare based on the specific vehicle tier selected.
*   **🔒 Concurrency Control (Pessimistic Row Locking):** Implements database-level transaction locks (`SELECT ... FOR UPDATE`) to prevent race conditions during concurrent operations, such as simultaneous driver acceptances and wallet transactions.
*   **💸 ACID-Compliant Financial Transactions:** Ensures that wallet charges, driver payouts, and booking updates succeed as a single atomic unit, with automatic rollbacks on failure.
*   **⏰ Multi-Threaded Background Scheduler:** Utilizes a custom `ScheduledExecutorService` running in the background to automatically transition scheduled future rides to active pending queues.
*   **🔑 JWT Session Security:** Cryptographic token-based session tracking with automatic client-side redirection on expiration.

---

## 🛠️ Technology Stack

*   **Backend:** Java 8 (Java Servlets API 3.1)
*   **Web Server:** Apache Tomcat 9.0
*   **Database:** MySQL Server 8.0
*   **Frontend:** HTML5, Vanilla CSS3 (Custom Dark Theme), and ES6+ JavaScript (AJAX/Fetch API)
*   **JSON Serialization:** Google Gson

---

## 📂 Project Directory Structure

Here are the key layers of the project:

*   [config/](file:///C:/Users/varse/OneDrive/Desktop/zoho/config): Database connection pool and Tomcat startup hooks.
*   [controller/](file:///C:/Users/varse/OneDrive/Desktop/zoho/controller): Servlets handling HTTP requests (Auth, Wallet, Bookings, etc.).
*   [dao/](file:///C:/Users/varse/OneDrive/Desktop/zoho/dao): Data Access Objects executing relational SQL queries.
*   [model/](file:///C:/Users/varse/OneDrive/Desktop/zoho/model): Plain Old Java Objects (POJOs) representing database entities.
*   [util/](file:///C:/Users/varse/OneDrive/Desktop/zoho/util): Graph pathfinding algorithms and JWT cryptographic tools.
*   [web/](file:///C:/Users/varse/OneDrive/Desktop/zoho/web): Frontend assets (HTML, CSS templates, JS controllers).

For a complete folder-by-folder layout and detailed architectural documentation, please see the [PROJECT_OVERVIEW.md](file:///C:/Users/varse/OneDrive/Desktop/zoho/PROJECT_OVERVIEW.md).

---

## 🚀 Getting Started & Setup

### 1. Database Initialization
1. Ensure MySQL Server is running on port `3306`.
2. Create a database named `cabapp`.
3. Import the [schema.sql](file:///C:/Users/varse/OneDrive/Desktop/zoho/schema.sql) file:
   ```sql
   SOURCE C:/Users/varse/OneDrive/Desktop/zoho/schema.sql;
   ```
4. Verify configuration in [DBConnection.java](file:///C:/Users/varse/OneDrive/Desktop/zoho/config/DBConnection.java) (default is `root` username and `root` password).

### 2. Compilation
Compile the Java source files using the PowerShell script:
```powershell
powershell -File .\compile.ps1
```

### 3. Deployment to Tomcat
Synchronize the build artifacts and frontend directories with your Tomcat deployment folder using:
```powershell
powershell -File .\setup_tomcat.ps1
```

### 4. Running the Application
1. In your Tomcat installation directory, execute the startup script:
   ```powershell
   .\bin\startup.bat
   ```
2. Navigate to your browser and access the application at:
   ```
   http://localhost:8080/cabapp/login
   ```
