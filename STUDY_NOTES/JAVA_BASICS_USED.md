# Java Basics Used in This Project

This guide explains **only** the Java concepts actually used in our 4 files (`Main.java`, `HotelRequest.java`, `TranslationService.java`, `DatabaseManager.java`).

---

## 1. Package, Class, Object, and `main` Method
- All 4 classes live in `package hotelconcierge;`.
- `HotelRequest` is a class (blueprint); `new HotelRequest(...)` creates an object.
- `Main.main(String[] args)` sets `System.out` and `System.err` to UTF-8 so Kannada (`ನನಗೆ ನೀರು ಬೇಕು.`) and Devanagari Hindi (`मुझे पानी चाहिए।`) display cleanly.

---

## 2. Variables, Unicode Code Points, and `Character` Methods
- Data types used: `int`, `double`, `char`, `boolean`, `String`.
- In `TranslationService.detectScript(String text)`, we inspect Unicode **code points**:
  ```java
  for (int i = 0; i < text.length(); ) {
      int cp = text.codePointAt(i);
      i += Character.charCount(cp);
      ...
  }
  ```
- Why `codePointAt(i)` + `Character` helpers?
  - `Character.isWhitespace(cp)` detects spaces/tabs/newlines.
  - `Character.isDigit(cp)` detects numbers (`0–9` and regional digits).
  - `Character.getType(cp)` detects punctuation and combining marks.
  - Hexadecimal ranges like `0x0C80`–`0x0CFF` (Kannada) and `0x0900`–`0x097F` (Devanagari) check the exact script block.

---

## 3. `Set<String>` (`HashSet`), `List<HotelRequest>` (`ArrayList`)
- `HINGLISH_WORDS`, `ROMAN_KANNADA_WORDS`, and `ENGLISH_WORDS` use `HashSet` for fast word lookup (`contains(word)`).
- `DatabaseManager.getAllRequests()` returns `ArrayList<HotelRequest>`.

---

## 4. Encapsulation & Constructor Overloading (`HotelRequest.java`)
- All 9 fields are `private` with `public` getters and setters.
- 2 constructors: 7 arguments for new requests, 9 arguments when loading from SQLite.

---

## 5. `static`, `final`, `if-else`, `switch`, Loops, and Exception Handling
- `static final`: constants like `MYMEMORY_API_URL`, `ENGLISH_CONFIRMATION`, and word sets.
- `if-else` & `switch`: menu choices, script priority checks, language-code mapping, and transliteration tables.
- `for` & `while`: looping through code points, words, database rows, menu iterations, and retry prompts.
- `try-catch`, `throws Exception`, and `try-with-resources`: safely handle API/network/input errors and auto-close JDBC connections.
