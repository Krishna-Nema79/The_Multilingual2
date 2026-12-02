# Database and JDBC Explained

This guide explains how our project stores guest requests permanently in **SQLite** (`hotel_concierge.db`) using **JDBC** and `PreparedStatement`.

---

## 1. Why We Use SQLite and JDBC
- **SQLite** stores the entire database in one file (`hotel_concierge.db`) inside the project folder—no separate database server installation is required.
- **JDBC** (Java Database Connectivity) lets Java open a `Connection`, run SQL queries with `PreparedStatement`, and read results with `ResultSet`.

---

## 2. Table Structure: `guest_requests`
Our database has **only one table** (`guest_requests`) with **9 columns**:

| Column Name | Type | Description |
| :--- | :--- | :--- |
| `request_id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | Unique row number (`1`, `2`, `3`, ...) |
| `staff_ticket` | `TEXT NOT NULL` | Unique ticket ID (`HTL-001`, `HTL-002`, ...) |
| `guest_name` | `TEXT NOT NULL` | Name entered by the guest |
| `original_message` | `TEXT NOT NULL` | Guest's original request |
| `detected_language` | `TEXT NOT NULL` | Detected language/variant (e.g., `Hinglish`, `Roman Kannada`) |
| `input_script` | `TEXT NOT NULL` | Detected script (`Latin`, `Devanagari`, `Kannada`, `Other`) |
| `translated_message` | `TEXT NOT NULL` | English translation for hotel staff |
| `confirmation_message` | `TEXT NOT NULL` | Confirmation message in guest's language & style |
| `created_at` | `TEXT NOT NULL` | Local timestamp added automatically by SQLite |

---

## 3. Preserving Existing Records Safely (`ensureInputScriptColumnExists`)
If an older `hotel_concierge.db` already exists without the `input_script` column, `DatabaseManager` does **not** delete the table or overwrite existing rows:
1. `createTableIfNotExists()` runs `CREATE TABLE IF NOT EXISTS guest_requests (...)`.
2. `ensureInputScriptColumnExists()` inspects `PRAGMA table_info(guest_requests)`.
3. If `input_script` is missing, it runs `ALTER TABLE guest_requests ADD COLUMN input_script TEXT NOT NULL DEFAULT 'Latin'`, keeping all earlier rows intact.

---

## 4. SQL Queries Used (with `PreparedStatement`)

### Generate Ticket ID (`generateNextTicketId`)
```sql
SELECT COALESCE(MAX(request_id), 0) + 1 AS next_id FROM guest_requests
```
Formats the number as `HTL-001`, `HTL-002`, etc.

### Insert Request (`saveRequest`)
```sql
INSERT INTO guest_requests
(staff_ticket, guest_name, original_message, detected_language, input_script, translated_message, confirmation_message)
VALUES (?, ?, ?, ?, ?, ?, ?)
```
We use `PreparedStatement` with `?` placeholders so apostrophes (like `"J'ai"` or `"hotel's"`) and non-English UTF-8 text (Devanagari/Kannada) save safely without SQL syntax errors or SQL injection.

### Retrieve Saved Requests (`getAllRequests`)
```sql
SELECT request_id, staff_ticket, guest_name, original_message,
       detected_language, input_script, translated_message, confirmation_message, created_at
FROM guest_requests ORDER BY request_id ASC
```
Loads every saved row into an `ArrayList<HotelRequest>` inside `try-with-resources`, which automatically closes `ResultSet`, `PreparedStatement`, and `Connection`.
