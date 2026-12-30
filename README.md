# SmartStudents — Student Management System

An Android Student Management System built with **Kotlin**, **Android XML (Material 3)**, **ViewBinding**, and a full **SQLite** database — developed for the Mobile Applications Development (1) Practical Final Project at the **Islamic University of Gaza**.

## Demo Login Credentials
- **Student ID:** `120221501`
- **Password:** `12345678`

*(You can also register a new account from the **Register** screen. The database starts with 5 sample student records.)*

## Features

### Core Screens (8 Required + Analytics)
1. **Splash Screen** — University logo, branding, animated loading progress bar, and auto-navigation to Login.
2. **Login Screen** — Authenticates against SQLite (`users` table) with hidden password toggle and validation.
3. **Register Screen** — Account creation with validation (Full Name, unique Student ID, Email, Major dropdown, Gender, Password & Confirm Password).
4. **Home Dashboard** — Personalized welcome card, live SQLite statistics (`Total Students`, `Avg GPA`, `Honor List`), Navigation Drawer, and quick actions grid.
5. **Students List** — `RecyclerView` (`ListAdapter` + `DiffUtil`) with real-time search, major filter chips, sorting, and swipe gestures (swipe right to edit, swipe left to delete with **Undo** Snackbar).
6. **Add / Edit Student (Shared Screen)** — Supports **Add**, **Edit**, and **Edit Profile** modes with persistent local photo storage and GPA validation (`0.00 - 4.00`). Student ID is locked in Edit Profile mode.
7. **Student Details** — Complete profile view with quick **Email**, **Call**, **WhatsApp (SMS fallback)**, and **Share** actions, plus Edit and confirmed Delete.
8. **My Profile** — Account details, Edit Profile, **Change Password** dialog, **Dark Mode** switch, **English / Arabic (RTL)** language switcher, and confirmed Logout.
9. **Statistics & Analytics** — KPI cards (Total, Avg GPA, Highest GPA & top student, Honor List ≥ 3.50), custom Canvas horizontal bar chart by major, and data tools.

### Highlights & Extra Additions
- **Full SQLite Database (`smart_students.db`, v4):** Normalized `users` and `students` tables with dynamic search/filter/sort queries and SQL aggregate analytics (`COUNT`, `AVG`, `MAX`, `GROUP BY`).
- **Security:** Salted **SHA-256** password hashing (`PasswordUtils`).
- **Persistent Photos:** User-selected photos are scaled and stored in app internal storage (`PhotoStorage`).
- **Export & Backup:** Export students to **CSV** (UTF-8 with BOM for Excel Arabic support) or formatted **PDF** (`PdfDocument`), plus **SQLite Backup & Restore** with validation via Storage Access Framework (no storage permissions required).
- **Modern UX:** Full **Dark Mode** palette (`values-night`) and **Arabic / English** localization with automatic **RTL / LTR** mirroring (`values-ar`).

## Project Structure
```text
app/src/main/java/com/mohammed/smartstudents/
├── SmartStudentsApp.kt              # Applies saved theme & language on startup
├── data/
│   ├── DatabaseHelper.kt            # SQLiteOpenHelper (CRUD, filter/sort, analytics)
│   ├── DataBackupManager.kt         # CSV/PDF export & DB backup/restore
│   ├── Models.kt                    # User, Student, StudentAnalytics, StudentSortOption
│   ├── PasswordUtils.kt             # Salted SHA-256 hashing & verification
│   ├── PhotoStorage.kt              # Internal storage photo scaling & binding
│   ├── PreferencesManager.kt        # Dark Mode & EN/AR language prefs
│   └── SessionManager.kt            # Logged-in session via SharedPreferences
└── ui/
    ├── SplashActivity.kt
    ├── LoginActivity.kt
    ├── RegisterActivity.kt
    ├── HomeActivity.kt
    ├── StudentsListActivity.kt
    ├── StudentAdapter.kt
    ├── AddEditStudentActivity.kt
    ├── StudentDetailsActivity.kt
    ├── ProfileActivity.kt
    ├── AnalyticsActivity.kt
    ├── MajorDistributionChartView.kt
    └── UiUtils.kt
```

## Tech Stack
- **Language:** Kotlin
- **UI:** Android XML, Material Components 3, ViewBinding, RecyclerView (`ListAdapter` + `DiffUtil`), Custom Canvas View
- **Storage:** SQLite (`SQLiteOpenHelper`), `SharedPreferences`, Internal App Storage
- **Min SDK:** 24 | **Compile / Target SDK:** 37

## Setup
1. Open the project in **Android Studio**.
2. Sync Gradle and run on an Android emulator or physical device.
3. Log in with `120221501` / `12345678`, or register a new student account.
