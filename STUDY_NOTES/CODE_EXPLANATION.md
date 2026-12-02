# Complete Code Explanation (File by File)

This guide explains every Java file in `src/main/java/hotelconcierge/`, matching the final source code.

---

## File 1: `HotelRequest.java`
Encapsulates one guest request with 9 `private` fields (`requestId`, `staffTicket`, `guestName`, `originalMessage`, `detectedLanguage`, `inputScript`, `translatedMessage`, `confirmationMessage`, `createdAt`), 2 constructors, and public getters/setters.

---

## File 2: `TranslationService.java`

### 1. `detectScript(String text)`
- Loops through every Unicode code point (`text.codePointAt(i)`).
- Calls `isIgnoredForScriptDetection(cp)` to skip whitespace, digits, symbols, and punctuation—including Devanagari Danda `।` (`0x0964`) and Double Danda `॥` (`0x0965`).
- Counts letters/marks in four buckets:
  - `kannadaCount` (`0x0C80`–`0x0CFF`)
  - `devanagariCount` (`0x0900`–`0x097F`)
  - `latinCount` (`A–Z`, `a–z`, `0x00C0`–`0x024F`)
  - `otherCount` (any other letter)
- Returns `"Kannada"`, `"Devanagari"`, `"Latin"`, `"Other"`, `"Mixed (Kannada + Latin)"`, or `"Mixed (Devanagari + Latin)"`. If both Kannada and Devanagari letters ever appeared together, picks the higher letter count.

### 2. `detectLanguageLabel(String text, String inputScript)`
Follows strict priority:
1. `"Kannada"` script -> `"Kannada"`
2. `"Devanagari"` script -> `"Hindi"`
3. `"Mixed (Kannada + Latin)"` -> `"Mixed Kannada-English"`
4. `"Mixed (Devanagari + Latin)"` -> `"Mixed Hindi-English"`
5. `"Latin"` script -> Counts `HINGLISH_WORDS`, `ROMAN_KANNADA_WORDS`, and `ENGLISH_WORDS` to detect `Hinglish`, `Mixed Hindi-English`, `Roman Kannada`, `Mixed Kannada-English`. If none match, uses **Lingua** confidence (`>= 0.65`) for English or secondary languages, returning `"Ambiguous"` if unclear.

### 3. `translateToEnglish(String text, String detectedLanguage, String inputScript)`
- Skips API call for `"English"`.
- Maps language to ISO code (`"hi"`, `"kn"`, `"fr"`, etc.) and calls `callMyMemory(text, sourceCode, "en")`.
- Prefers MyMemory's exact neural `"MT!"` translation match inside `"matches"`.
- If MyMemory echoes Romanized Hindi/Kannada unchanged, calls `transliterateRomanToNative(...)` (Google Input Tools) and retries MyMemory; if still unchanged from non-English input, throws an error.

### 4. `generateConfirmation(String englishConfirmation, String detectedLanguage, String inputScript)`
- Returns `englishConfirmation` for `"English"`.
- Translates via MyMemory `en|hi` or `en|kn` (or secondary code).
- If `inputScript` has native script (`Kannada` or `Devanagari`), returns the native script confirmation directly (so Kannada/Mixed-Kannada-with-script receives Kannada script, and Devanagari receives Devanagari).
- If `inputScript` is purely `Latin` for `Hinglish` / `Mixed Hindi-English` or `Roman Kannada` / `Mixed Kannada-English`, transliterates the live MyMemory response into Roman letters.

---

## File 3: `DatabaseManager.java`
- Connects to `jdbc:sqlite:hotel_concierge.db`.
- Constructor runs `createTableIfNotExists()` and `ensureInputScriptColumnExists()` (`PRAGMA table_info` + `ALTER TABLE` if needed) so existing records are preserved safely.
- Validates non-null request fields in `saveRequest(HotelRequest)` and uses `PreparedStatement` for `generateNextTicketId()`, `saveRequest(HotelRequest)`, and `getAllRequests()`.

---

## File 4: `Main.java`
- Displays the welcome screen and 3-option menu (`Submit Guest Request`, `View All Saved Requests`, `Exit`).
- In `submitGuestRequest()`, runs `detectScript` -> `detectLanguageLabel` -> optional `askManualLanguageSelection` (if ambiguous) -> `translateToEnglish` -> `generateNextTicketId` -> `generateConfirmation` -> `saveRequest` -> prints Staff Ticket and Guest Confirmation.
