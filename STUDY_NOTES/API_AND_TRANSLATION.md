# Unicode Script Detection, Language Identification, APIs & Translation

This guide explains **why** deterministic Unicode script detection must run first, and how our translation pipeline works.

---

## 1. Why Script Detection Must Come Before Language Identification
A statistical library like **Lingua** guesses language from letter patterns (`n-grams`). That fails in two ways:
1. For short Romanized sentences (`"mujhe paani chahiye"`), Lingua may guess `"English"` because the letters are `A–Z`.
2. Mixing a script-guessing library when clear native script characters exist can cause mistakes.

Meanwhile, checking raw character blocks blindly without ignoring punctuation ALSO causes bugs:
- For example, `ದಯವಿಟ್ಟು ನನ್ನ ಕೋಣೆಯನ್ನು ಸ್ವಚ್ಛಗೊಳಿಸಿ।` is 100% **Kannada** words, ending with the `।` sentence mark (`U+0964`, Devanagari Danda).
- If punctuation is not ignored, a naive check sees `U+0964` inside `U+0900`–`U+097F` and falsely classifies the whole Kannada sentence as **Devanagari Hindi**!

### How Our Deterministic Unicode Fix Solves This
`TranslationService.detectScript(String text)` inspects every Unicode **code point**:
1. **Ignores** whitespace, digits, and all punctuation (explicitly ignoring `U+0964` `।` and `U+0965` `॥`).
2. **Counts** real letters/combining marks in each Unicode block:
   - **Kannada**: `U+0C80`–`U+0CFF`
   - **Devanagari**: `U+0900`–`U+097F`
   - **Latin**: `U+0041`–`U+005A`, `U+0061`–`U+007A`, `U+00C0`–`U+024F`
3. **Rule Priority**:
   - Pure Kannada letters -> `"Kannada"` script -> `"Kannada"` language (never Hindi!).
   - Pure Devanagari letters -> `"Devanagari"` script -> `"Hindi"` language (never Kannada!).
   - Both Kannada + Latin letters (e.g. `"AC ಕೆಲಸ ಮಾಡುತ್ತಿಲ್ಲ"`) -> `"Mixed (Kannada + Latin)"` -> `"Mixed Kannada-English"` (translated with `kn|en`, confirmed in Kannada script!).
   - Both Devanagari + Latin letters (e.g. `"AC नहीं चल रहा"`) -> `"Mixed (Devanagari + Latin)"` -> `"Mixed Hindi-English"` (translated with `hi|en`, confirmed in Devanagari!).
   - Pure Latin letters -> Word-clue scoring (`HINGLISH_WORDS`, `ROMAN_KANNADA_WORDS`, `ENGLISH_WORDS`) + Lingua confidence + manual menu if ambiguous.

---

## 2. Translation APIs Used (Free, No Key Required)
1. **MyMemory Translation API** (`https://api.mymemory.translated.net/get`):
   - HTTP `GET` with `q` and `langpair` (`hi|en`, `kn|en`, `en|hi`, `en|kn`, etc.).
   - `parseMyMemoryResponse` checks `quotaFinished`, checks `responseStatus == 200`, and prefers `"created-by": "MT!"` (neural match) inside `"matches"`.
2. **Google Input Tools** (`https://inputtools.google.com/request`):
   - Optional fallback if MyMemory echoes Romanized Hindi/Kannada back unchanged.

---

## 3. Style-Matched Guest Confirmation
- Kannada script or `Mixed (Kannada + Latin)` -> Kannada script confirmation (`ನಿಮ್ಮ ವಿನಂತಿಯನ್ನು ಸ್ವೀಕರಿಸಲಾಗಿದೆ...`)
- Devanagari script or `Mixed (Devanagari + Latin)` -> Devanagari Hindi confirmation (`आपका अनुरोध मिल गया है...`)
- Latin `Hinglish` / `Mixed Hindi-English` -> Romanized Hindi confirmation
- Latin `Roman Kannada` / `Mixed Kannada-English` -> Roman Kannada confirmation
- `English` -> English confirmation
