# CareChime - Medicine Reminder System

A senior-friendly Java Swing desktop application with MySQL database integration that helps users schedule, track, update, and delete daily medicine reminders with automated audio alarms.

## Key Features
- **Full CRUD Database Storage:** Automatically saves, loads, updates, and deletes reminders in MySQL (`user_db`).
- **Multi-Day Scheduling:** Add a single reminder or repeat a medicine schedule across multiple days at once (e.g., 30 days).
- **Automated Audio Alarm:** Background timer checks date and time every 3 seconds and plays a continuous audio alert (`alarm.wav` / `sound1.wav`) with a one-click **STOP ALARM** button.
- **Accessible Interface:** High-contrast layout with large fonts designed for readability.

## Tech Stack
- **Language:** Java (JDK 24)
- **GUI Framework:** Java Swing (`JFrame`, `JTable`)
- **Database:** MySQL Server 8.0 + JDBC (`mysql-connector-j`)
- **IDE:** Apache NetBeans

## Database Setup (MySQL)
Run the following SQL script in **MySQL Workbench** before running the application:

```sql
CREATE DATABASE IF NOT EXISTS user_db;
USE user_db;

CREATE TABLE IF NOT EXISTS reminders (
    id INT PRIMARY KEY AUTO_INCREMENT,
    med_name VARCHAR(100) NOT NULL,
    med_date VARCHAR(20) NOT NULL,
    hour24 INT NOT NULL,
    minute INT NOT NULL,
    display_time VARCHAR(20) NOT NULL
);
```

## How to Run
1. Clone or download this repository.
2. Open the project in **Apache NetBeans** (or any Java IDE).
3. Add **`mysql-connector-j`** (`.jar`) to your project's **Libraries / Classpath**.
4. Update the MySQL username and password in `MedSave.java` inside `getConnection()` if needed (default: user `"root"`, password `""`).
5. Run **`MedSave.java`**.


