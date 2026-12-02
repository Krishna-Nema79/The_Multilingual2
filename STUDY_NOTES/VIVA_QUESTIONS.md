# 40 Viva Questions and Beginner-Friendly Answers

All 40 questions and answers match our actual deterministic Unicode + MyMemory Java implementation.

---

## Part 1: Project-Related Questions (1–10)

1. **What is the title and main goal of your project?**  
   **Answer:** *The Multilingual Hotel Concierge*. It detects a guest's writing script and language, translates requests into English for hotel staff, creates a staff ticket, generates a confirmation matching the guest's language and script style, and stores everything in SQLite.

2. **Which three languages are prioritized in your project?**  
   **Answer:** English, Hindi (Devanagari, Hinglish, Mixed Hindi-English), and Kannada (Kannada script, Roman Kannada, Mixed Kannada-English). Secondary languages like French, Spanish, and German are also supported.

3. **Why did you separate Hinglish and Roman Kannada from English?**  
   **Answer:** Guests often write Hindi (`mujhe paani chahiye`) or Kannada (`nanage neeru beku`) in Latin letters; treating all Latin text as English would fail to translate their requests.

4. **What are the 3 menu options in your application?**  
   **Answer:** 1. Submit Guest Request, 2. View All Saved Requests, and 3. Exit.

5. **What does the Internal Staff Ticket display?**  
   **Answer:** `Ticket ID`, `Guest Name`, `Detected Language`, `Original Request`, and `English Translation`.

6. **How is the Staff Ticket ID generated?**  
   **Answer:** `DatabaseManager.generateNextTicketId()` finds `MAX(request_id) + 1` in `guest_requests` and formats it as `HTL-001`, `HTL-002`, etc.

7. **How does guest confirmation match the guest's writing style?**  
   **Answer:** Kannada script gets Kannada script confirmation, Devanagari Hindi gets Devanagari confirmation, Latin Hinglish gets Romanized Hindi confirmation, and Latin Roman Kannada gets Roman Kannada confirmation.

8. **What happens if the input text is genuinely ambiguous?**  
   **Answer:** `Main.askManualLanguageSelection()` lets the user pick the language manually (`1–7`) instead of guessing English.

9. **What happens if a guest enters empty text or only numbers/symbols like `12345 ???`?**  
   **Answer:** Empty input is rejected in `Main.submitGuestRequest()`, and numbers/symbols-only input is rejected by `detectScript()` before any API call.

10. **Does your application ever display hardcoded fake translations?**  
    **Answer:** No. If translation fails or returns non-English text unchanged, it shows `[Translation Error]` and asks whether to retry.

---

## Part 2: Java and OOPS Questions (11–20)

11. **Which Java version and IDE did you use?**  
    **Answer:** Java 17 (JDK 17) in Apache NetBeans IDE using Maven (`pom.xml`).

12. **What are the 4 Java classes in your project?**  
    **Answer:** `Main.java`, `HotelRequest.java`, `TranslationService.java`, and `DatabaseManager.java`.

13. **Where is Encapsulation demonstrated?**  
    **Answer:** In `HotelRequest.java`, where all 9 fields are `private` and accessed only through `public` getters and setters.

14. **Why does `HotelRequest` have two constructors?**  
    **Answer:** A 7-parameter constructor creates a new request before saving, and a 9-parameter constructor loads saved rows (including `requestId` and `createdAt`) from SQLite.

15. **Why did you use `text.codePointAt(i)` and `Character.charCount(cp)` in `detectScript()`?**  
    **Answer:** To inspect exact Unicode code points safely across all scripts, ignoring whitespace, digits, and punctuation.

16. **What Unicode ranges identify Kannada, Devanagari, and Latin letters?**  
    **Answer:** Kannada is `U+0C80`–`U+0CFF`, Devanagari is `U+0900`–`U+097F`, and Latin letters are `U+0041`–`U+005A`, `U+0061`–`U+007A`, and `U+00C0`–`U+024F`.

17. **Why did you configure `UTF-8` on `System.out` and `Scanner` in `Main.java`?**  
    **Answer:** So Kannada and Devanagari characters print and read cleanly in the console instead of turning into `?`.

18. **Why do you use `Set<String>` (`HashSet`) and `List<HotelRequest>` (`ArrayList`)?**  
    **Answer:** `HashSet` provides fast lookup for Hinglish/Roman Kannada/English clue words, and `ArrayList` holds dynamically sized rows returned from SQLite.

19. **How does exception handling work in your project?**  
    **Answer:** `TranslationService` throws descriptive `Exception` messages, and `Main` catches them in `try-catch` to offer a retry prompt without crashing.

20. **What does `try-with-resources` do in `DatabaseManager.java`?**  
    **Answer:** It automatically closes JDBC `Connection`, `PreparedStatement`, and `ResultSet` resources when the block exits.

---

## Part 3: Unicode Script Bug, Detection & Translation Questions (21–30)

21. **Why must Unicode script detection run before language identification?**  
    **Answer:** Because native script evidence (`U+0C80`–`U+0CFF` for Kannada, `U+0900`–`U+097F` for Devanagari) is 100% deterministic and must never be overridden by a probabilistic library.

22. **Why did `ದಯವಿಟ್ಟು ನನ್ನ ಕೋಣೆಯನ್ನು ಸ್ವಚ್ಛಗೊಳಿಸಿ।` previously get labelled as Hindi/Devanagari?**  
    **Answer:** Because the sentence ends with the `।` mark (`U+0964`, Devanagari Danda punctuation), and an earlier version checked `U+0900`–`U+097F` before `U+0C80`–`U+0CFF` without ignoring punctuation. Ignoring punctuation fixes it completely.

23. **How are mixed-script inputs like `"AC ಕೆಲಸ ಮಾಡುತ್ತಿಲ್ಲ"` handled?**  
    **Answer:** `detectScript()` counts both Kannada and Latin letters, returns `"Mixed (Kannada + Latin)"`, routes it as `"Mixed Kannada-English"` (`kn|en`), and confirms in Kannada script.

24. **How do you distinguish `"Hinglish"` from `"Mixed Hindi-English"` in Latin script?**  
    **Answer:** Both contain Romanized Hindi clues; if 3 or more English clue words are also present (`Please`, `extra`, `towel`, `clean`, `check`, `it`), it is classified as `Mixed Hindi-English`.

25. **How do you distinguish `"Roman Kannada"` from `"Mixed Kannada-English"` in Latin script?**  
    **Answer:** Inputs with Kannada clues are `Roman Kannada`, and when English words outnumber Kannada words or reach 3+ (`Nanage one glass water beku.`), they are classified as `Mixed Kannada-English`.

26. **Where is the `Lingua` library used now?**  
    **Answer:** Only when Latin text has no Hindi/Kannada clues (or for non-Indian scripts in `"Other"`), to identify English or secondary languages like French/Spanish/German.

27. **Which translation API does your project use, and does it need an API key?**  
    **Answer:** The free **MyMemory Translation API** (`https://api.mymemory.translated.net/get`), which requires no API key.

28. **Why do you check `"created-by": "MT!"` inside MyMemory's `"matches"` array?**  
    **Answer:** To pick MyMemory's exact neural machine translation instead of noisy fuzzy crowd matches.

29. **How do you generate Hinglish and Roman Kannada confirmations without hardcoding?**  
    **Answer:** We translate the confirmation live via MyMemory (`en|hi` or `en|kn`) and transliterate the Devanagari/Kannada characters into Latin letters when the guest typed in Latin script.

30. **How do you handle MyMemory's free quota limit or unchanged output?**  
    **Answer:** `parseMyMemoryResponse()` checks `"quotaFinished": true`, and `translateToEnglish()` rejects outputs identical to non-English inputs.

---

## Part 4: Database and JDBC Questions (31–40)

31. **What is the database filename and table name?**  
    **Answer:** `hotel_concierge.db`, with one table named `guest_requests`.

32. **What are the 9 columns stored in `guest_requests`?**  
    **Answer:** `request_id`, `staff_ticket`, `guest_name`, `original_message`, `detected_language`, `input_script`, `translated_message`, `confirmation_message`, and `created_at`.

33. **How did you preserve existing records when updating the database schema?**  
    **Answer:** `ensureInputScriptColumnExists()` checks `PRAGMA table_info(guest_requests)` and uses `ALTER TABLE` if needed instead of dropping the table, and we corrected the misclassified Kannada test row without deleting any records.

34. **What is JDBC?**  
    **Answer:** Java Database Connectivity—Java's API (`DriverManager`, `Connection`, `PreparedStatement`, `ResultSet`) for working with databases.

35. **Which driver JAR enables SQLite in Maven?**  
    **Answer:** `org.xerial:sqlite-jdbc` (`3.45.1.0`) in `pom.xml`.

36. **Why do you use `PreparedStatement` instead of string concatenation?**  
    **Answer:** It prevents SQL injection and avoids SQL syntax errors with apostrophes and Unicode characters.

37. **How does `saveRequest()` retrieve the auto-generated `request_id`?**  
    **Answer:** Using `PreparedStatement.RETURN_GENERATED_KEYS` and `pstmt.getGeneratedKeys()`.

38. **What is the difference between `execute()`, `executeUpdate()`, and `executeQuery()`?**  
    **Answer:** `execute()` runs DDL like `CREATE TABLE`, `executeUpdate()` runs `INSERT`/`UPDATE`, and `executeQuery()` runs `SELECT` and returns a `ResultSet`.

39. **How do you verify persistence across restarts?**  
    **Answer:** Exit with Option 3, restart in NetBeans, and choose Option 2 (`View All Saved Requests`)—all saved records load from `hotel_concierge.db`.

40. **Why are rows ordered by `request_id ASC`?**  
    **Answer:** So saved requests always appear in chronological submission order (`HTL-001`, `HTL-002`, ...).
