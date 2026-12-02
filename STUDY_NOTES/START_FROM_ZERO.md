# Start From Zero: Understanding the Whole Project

This guide explains the project from absolute basics so all four beginners can understand **what** the application does and **how** it works step by step.

---

## 1. What Problem Does This Project Solve?
Hotel guests write requests in **English**, **Hindi**, or **Kannada**—either in native scripts or in English (Latin) letters:
- **Kannada script**: `ನನಗೆ ನೀರು ಬೇಕು.` or `ದಯವಿಟ್ಟು ನನ್ನ ಕೋಣೆಯನ್ನು ಸ್ವಚ್ಛಗೊಳಿಸಿ।`
- **Roman Kannada**: `nanage neeru beku`
- **Devanagari Hindi**: `मुझे पानी चाहिए।`
- **Hinglish**: `mujhe paani chahiye`
- **Mixed forms**: `AC ಕೆಲಸ ಮಾಡುತ್ತಿಲ್ಲ`, `AC kaam nahi kar raha hai, please check it.`, `Nanage one glass water beku.`

Hotel staff need every ticket translated into **English**. Meanwhile, the guest should receive a polite confirmation in **their own language and writing style**.

---

## 2. Why Unicode Script Detection Comes First
Every character on a computer has a unique **Unicode code point** (like a serial number):
- **Kannada letters**: `U+0C80` to `U+0CFF`
- **Devanagari letters**: `U+0900` to `U+097F`
- **Latin letters**: `U+0041`–`U+005A` (`A–Z`), `U+0061`–`U+007A` (`a–z`), and accented Latin (`U+00C0`–`U+024F`)

### Why We Must Ignore Punctuation, Numbers, and Whitespace
Some punctuation marks—like the vertical bar sentence stopper `।` (`U+0964`, Devanagari Danda)—sit inside the Devanagari Unicode block even when a user types a Kannada sentence like `ದಯವಿಟ್ಟು ನನ್ನ ಕೋಣೆಯನ್ನು ಸ್ವಚ್ಛಗೊಳಿಸಿ।`!  
If a program stops as soon as it sees `।`, it wrongly labels the entire Kannada sentence as Devanagari Hindi.

Therefore, `TranslationService.detectScript(text)`:
1. Loops through every Unicode code point.
2. **Ignores** whitespace, digits, and all punctuation (including `।` `U+0964` and `॥` `U+0965`).
3. **Counts** how many actual Kannada, Devanagari, and Latin letters appear.
4. Returns `"Kannada"`, `"Devanagari"`, `"Latin"`, `"Other"`, or `"Mixed (Kannada + Latin)"` / `"Mixed (Devanagari + Latin)"`.

Only **after** script detection runs does `detectLanguageLabel(...)` classify the language:
- `Kannada` script -> always `Kannada` (never Hindi, never relies on Lingua!).
- `Devanagari` script -> always `Hindi` (never Kannada, never relies on Lingua!).
- `Latin` script -> checks Romanized Hindi (`HINGLISH_WORDS`) and Romanized Kannada (`ROMAN_KANNADA_WORDS`) clues alongside English words and Lingua.

---

## 3. The 4 Java Classes
| Class | Simple Role |
| :--- | :--- |
| `Main.java` | Welcome screen, 3-option console menu, manual fallback prompt for ambiguous text, and display |
| `TranslationService.java` | Deterministic Unicode script detection, language detection, MyMemory translation, and style-matched confirmations |
| `HotelRequest.java` | Holds all 9 fields of one request safely (`private` variables + getters/setters) |
| `DatabaseManager.java` | Saves and reads rows in `hotel_concierge.db` (`guest_requests` table) using JDBC |
