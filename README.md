# The Multilingual Hotel Concierge

## 1. Project Title
**The Multilingual Hotel Concierge**

---

## 2. Abstract
In hotels serving Indian and international guests, language differences between guests and hotel staff can cause delays and misunderstandings. **The Multilingual Hotel Concierge** is a simple Java console (CLI) application built with Object-Oriented Programming (OOPS) principles. Its primary focus is **English, Hindi (Devanagari & Romanized Hinglish), and Kannada (Kannada script & Roman Kannada)**—including **Mixed Hindi-English**, **Mixed Kannada-English**, and **Mixed-script sentences**—while keeping support for secondary languages such as French, Spanish, and German. The application inspects exact Unicode code points (ignoring whitespace, digits, and punctuation) to identify the writing system deterministically before running language identification, translates requests to English via the free **MyMemory Translation API** (no API key required), creates a unique internal staff ticket (`HTL-001`, ...), generates a style-matched guest confirmation, and stores all records in SQLite (`hotel_concierge.db`) using JDBC.

---

## 3. Problem Statement & Core Functions
A boutique hotel chain wants a kiosk tool that translates guest requests into English for hotel staff while replying to the guest in their native language.

1. **Deterministic Unicode Script Detection**: Counts actual Unicode code points for **Kannada (`U+0C80`–`U+0CFF`)**, **Devanagari (`U+0900`–`U+097F`)**, and **Latin (`U+0041`–`U+005A`, `U+0061`–`U+007A`, `U+00C0`–`U+024F`)**, ignoring whitespace, numbers, and punctuation (including Devanagari Danda `।` `U+0964` so a Kannada sentence ending in `।` is never misclassified as Devanagari).
2. **Script-First Language Identification**:
   - Kannada script -> `Kannada`
   - Devanagari script -> `Hindi`
   - Mixed-script (`Kannada + Latin` / `Devanagari + Latin`) -> `Mixed Kannada-English` / `Mixed Hindi-English`
   - Latin script -> Distinguishes `English`, `Hinglish`, `Mixed Hindi-English`, `Roman Kannada`, `Mixed Kannada-English`, or secondary languages (`Lingua`), prompting manual choice if genuinely ambiguous.
3. **English Translation**: Uses MyMemory (`hi|en`, `kn|en`, etc.) with neural `"MT!"` match selection and Google Input Tools fallback for Romanized text; skips API calls for English.
4. **Style-Matched Guest Confirmation**: Returns English, Devanagari Hindi, Kannada script, Hinglish (Romanized Hindi), or Roman Kannada confirmations matching the guest's language and script.
5. **SQLite Persistence**: Stores all 9 columns (`request_id`, `staff_ticket`, `guest_name`, `original_message`, `detected_language`, `input_script`, `translated_message`, `confirmation_message`, `created_at`) in `guest_requests` using `PreparedStatement`.

---

## 4. Technologies Used
- **Java 17** & **Apache NetBeans IDE** (Maven project)
- **Deterministic Unicode Code-Point Analysis** + **Lingua** (`1.2.2`)
- **Java 17 `HttpClient`** + **Google Gson** (`2.10.1`)
- **MyMemory Free Translation API** (`https://api.mymemory.translated.net/get`) & **Google Input Tools** (`https://inputtools.google.com/request`)
- **SQLite** (`hotel_concierge.db`) via **JDBC** (`sqlite-jdbc` `3.45.1.0`)

---

## 5. How to Open and Run in Apache NetBeans IDE
1. Open **Apache NetBeans IDE**.
2. Click **File** -> **Open Project...** and select the project folder containing `pom.xml`.
3. Right-click **The Multilingual Hotel Concierge** -> **Clean and Build**.
4. Click **Run** (or press `F6`).
5. Click inside the **Output** window and enter `1`, `2`, or `3`.
