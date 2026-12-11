
# Smart Hotel Reservation & Room Allocation System

A simple, Object-Oriented Java desktop application for managing hotel room searches, bookings, dynamic pricing, cancellation refunds, and reception desk operations using **Java Swing** and **MySQL (JDBC)**.

Developed for **CSE222: Object Oriented Programming Laboratory** at **Daffodil International University (DIU)**.

---

## Features

- **Role-Based Login & Registration:** Separate views for **Admin (Receptionist)** and **Guest (Customer)**.
- **Date-Wise Room Search:** Finds available rooms by check-in/check-out dates and room type while excluding booked or maintenance rooms.
- **Auto-Allocation & Conflict Prevention:** Automatically assigns the best free room and prevents double-booking using `synchronized` methods and MySQL ACID transactions.
- **Dynamic Pricing (Polymorphic):** Supports Standard, Seasonal, Occupancy-Based, and Combined Dynamic pricing.
- **Invoices & Tiered Refunds:** Generates instant text invoices and calculates cancellation refunds (`>= 7 days: 100%`, `3–6 days: 50%`, `< 3 days: 0%`).
- **Admin Controls & Background Reports:** Add rooms, update room status, handle Check-In/Check-Out, and generate occupancy/revenue reports on a background thread.

---

## Project Structure

```text
SmartHotelReservationSystem/
├── database/
│   └── schema.sql            # MySQL database & sample data
└── src/
    ├── Main.java             # Entry point (Run this file!)
    ├── model/                # User (abstract), Customer, Admin, Room, Booking
    ├── pricing/              # PricingStrategy (interface) + 4 pricing classes
    ├── exception/            # InvalidDate, RoomUnavailable, BookingNotFound
    ├── database/             # HotelDatabase.java (JDBC + core logic)
    ├── thread/               # ReportThread.java (Multithreading)
    └── gui/                  # LoginWindow.java, HotelDashboard.java
```

---

## What You Need Before Running

1. **Java JDK 17 or higher** (e.g., OpenJDK)
2. **IntelliJ IDEA** (Community Edition is free)
3. **XAMPP** (for running MySQL and phpMyAdmin)
4. **MySQL JDBC Driver:** Download `mysql-connector-j-8.4.0.jar` (or any 8.x version) from the official MySQL website.

---

## Step-by-Step Setup Guide

### Step 1: Set Up the MySQL Database
1. Open **XAMPP Control Panel** and click **Start** next to **Apache** and **MySQL**.
2. Open your browser and go to `http://localhost/phpmyadmin`.
3. Click the **Import** tab at the top.
4. Click **Choose File**, select `database/schema.sql` from this project, scroll down, and click **Import**.
5. You will see a new database named **`smart_hotel_db`** with 6 tables and sample data ready to use.

*(Default XAMPP settings are used: Host `localhost:3306`, User `root`, Password empty `""`.)*

### Step 2: Open in IntelliJ IDEA
1. Download or clone this repository to your computer.
2. Place **`mysql-connector-j-8.4.0.jar`** inside the main project folder.
3. Open **IntelliJ IDEA** → click **File → Open** → select the project folder.
4. In the left **Project** panel:
   - Right-click the **`src`** folder → **Mark Directory as → Sources Root** (the folder icon will turn blue).
   - Right-click **`mysql-connector-j-8.4.0.jar`** → **Add as Library...** → click **OK**.
5. Make sure a JDK is selected under **File → Project Structure → Project → SDK**.

### Step 3: Run the Application
1. Make sure **MySQL** is still running in XAMPP.
2. Open **`src/Main.java`** in IntelliJ IDEA.
3. Click the green **Play (▶)** button next to `public static void main` and choose **Run 'Main.main()'**.

---

## Demo Login Accounts

| Role | Email | Password |
|---|---|---|
| **Admin / Receptionist** | `admin@smarthotel.com` | `admin123` |
| **Guest (Customer)** | `palash@diu.edu.bd` | `1234` |
| **Guest (Customer)** | `maria@diu.edu.bd` | `1234` |

*(You can also click **Register Guest** on the login screen to create a new account.)*

---

## OOP Concepts Demonstrated

- **Encapsulation:** Private fields with validation setters in `model/` (`User`, `Room`, `Booking`).
- **Abstraction:** `abstract class User` with abstract `getRole()` method.
- **Inheritance:** `Customer` and `Admin` extend `User`.
- **Interface & Polymorphism:** `PricingStrategy` interface implemented by 4 pricing classes, plus polymorphic `User` login.
- **Custom Exception Handling:** `InvalidDateException`, `RoomUnavailableException`, and `BookingNotFoundException`.
- **Multithreading & Synchronization:** `ReportThread extends Thread` for non-blocking reports and `synchronized` booking methods.

---

## Team Members (Dept. of CSE, DIU)

| Student Name | Student ID |
|---|---|
| Nahmida Akter Maria | 252-15-040 |
| M S Zafrin Sultana | 252-15-988 |
| Afrina Asad Ayshi | 252-15-992 |
| Aysa Atia | 252-15-952 |
| Mahmudul Hasan Palash | 252-15-979 |

**Supervised By:** Syed Eftasum Alam, Lecturer, Department of CSE, Daffodil International University.
