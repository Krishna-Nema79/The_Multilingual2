# Four-Member Team Preparation Plan

Each member owns one primary area, and every member should understand the entire 4-class workflow so anyone can answer viva questions confidently.

---

## Member 1: CLI, Menu Flow, and Ambiguous Input Handling

- **Primary Responsibility**: Welcome screen, 3-option console menu, UTF-8 input/output, manual language selection for ambiguous sentences, and retry loop.
- **Files to Study First**: `STUDY_NOTES/START_FROM_ZERO.md`, `src/main/java/hotelconcierge/Main.java`, `pom.xml`.
- **Methods to Master**: `Main.main()`, `run()`, `printMenu()`, `submitGuestRequest()`, `askManualLanguageSelection()`, `viewAllSavedRequests()`.
- **Also Understand**: Deterministic Unicode script detection (Member 2), `HotelRequest` (Member 3), and SQLite persistence (Member 4).

---

## Member 2: Deterministic Unicode Script Detection, Language Identification & Translation

- **Primary Responsibility**: Unicode code-point counting (`U+0C80`–`U+0CFF` Kannada, `U+0900`–`U+097F` Devanagari, Latin) while ignoring whitespace/digits/punctuation (`U+0964` `।`), mixed-script detection, Hinglish/Roman Kannada clue scoring, Lingua fallback, MyMemory HTTP GET + Gson parsing, and quota/error checks.
- **Files to Study First**: `STUDY_NOTES/API_AND_TRANSLATION.md`, `src/main/java/hotelconcierge/TranslationService.java`.
- **Methods to Master**: `detectScript()`, `isIgnoredForScriptDetection()`, `detectLanguageLabel()`, `translateToEnglish()`, `parseMyMemoryResponse()`.
- **Key Bug to Explain Confidently**: Why `ದಯವಿಟ್ಟು ನನ್ನ ಕೋಣೆಯನ್ನು ಸ್ವಚ್ಛಗೊಳಿಸಿ।` previously failed because of `।` (`U+0964`) and how ignoring punctuation + counting Unicode code points fixed it deterministically.
- **Also Understand**: Menu flow (Member 1), confirmations (Member 3), and SQLite columns (Member 4).

---

## Member 3: Staff Ticket, Style-Matched Confirmation, and Encapsulation

- **Primary Responsibility**: `HotelRequest` data model (Encapsulation), Internal Staff Ticket (`HTL-001`, showing original + English translation), and style-matched confirmation (`generateConfirmation` using `inputScript`).
- **Files to Study First**: `src/main/java/hotelconcierge/HotelRequest.java`, `Main.displayCompletedRequest()`, `TranslationService.generateConfirmation()`.
- **Methods to Master**: `HotelRequest` constructors/getters/setters, `DatabaseManager.generateNextTicketId()`, `transliterateDevanagariToRoman()`, `transliterateKannadaToRoman()`.
- **Also Understand**: Menu flow (Member 1), Unicode script detection & MyMemory (Member 2), and `saveRequest` (Member 4).

---

## Member 4: SQLite Database, Record Preservation, and Regression Testing

- **Primary Responsibility**: SQLite (`hotel_concierge.db`), JDBC, preserving existing records during schema updates (`ensureInputScriptColumnExists`), fixing misclassified historical test records cleanly, `PreparedStatement` `INSERT`/`SELECT`, and regression testing across Kannada, Hindi, English, Hinglish, Roman Kannada, and mixed-script sentences.
- **Files to Study First**: `STUDY_NOTES/DATABASE_EXPLANATION.md`, `src/main/java/hotelconcierge/DatabaseManager.java`, `pom.xml`.
- **Methods to Master**: `DatabaseManager()`, `createTableIfNotExists()`, `ensureInputScriptColumnExists()`, `generateNextTicketId()`, `saveRequest()`, `getAllRequests()`.
- **Also Understand**: Menu flow (Member 1), Unicode script detection & MyMemory (Member 2), and confirmation formatting (Member 3).
