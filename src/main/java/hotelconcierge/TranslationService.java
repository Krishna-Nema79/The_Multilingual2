package hotelconcierge;

import com.github.pemistahl.lingua.api.Language;
import com.github.pemistahl.lingua.api.LanguageDetector;
import com.github.pemistahl.lingua.api.LanguageDetectorBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;

/**
 * TranslationService handles deterministic Unicode script detection,
 * language identification, English translation, and guest confirmation generation.
 *
 * Priority Languages: English, Hindi (Devanagari & Hinglish), Kannada (Kannada script & Roman Kannada),
 * plus Mixed Hindi-English and Mixed Kannada-English.
 */
public class TranslationService {

    public static final String MYMEMORY_API_URL = "https://api.mymemory.translated.net/get";
    public static final String TRANSLITERATE_API_URL = "https://inputtools.google.com/request";

    private static final Set<String> HINGLISH_WORDS = new HashSet<>(Arrays.asList(
            "mujhe", "mujhko", "mera", "meri", "mere", "paani", "pani", "chahiye",
            "chaiye", "chahie", "ek", "do", "teen", "takiya", "takiye", "kamra",
            "saaf", "kar", "karo", "karna", "karwa", "karva", "dijiye", "dejiye",
            "dena", "bhej", "bhejo", "bhejiye", "kaam", "nahi", "nahin", "raha",
            "rahi", "rahe", "hai", "hain", "kripya", "kripaya", "madad", "garam",
            "thanda", "khana", "chaabi", "tauliya", "jaldi", "chalu", "band",
            "aap", "aapka", "hum", "hamara", "kya", "chadar", "lie", "liye", "lao"
    ));

    private static final Set<String> ROMAN_KANNADA_WORDS = new HashSet<>(Arrays.asList(
            "nanage", "nange", "nanna", "nimma", "neeru", "niru", "beku", "beda",
            "dayavittu", "dayavitu", "madi", "maadi", "kodi", "kodu", "kodri",
            "kelasa", "maduttilla", "madthilla", "agtilla", "aagtilla", "aagthilla",
            "illa", "ide", "idhe", "kothadi", "dimbu", "bisi", "thandi", "oota",
            "sahaya", "swalpa", "ondu", "eradu", "kalsi", "kalisi", "hechhuvari",
            "yelli", "chennagilla", "kottadi", "bekagide"
    ));

    private static final Set<String> ENGLISH_WORDS = new HashSet<>(Arrays.asList(
            "i", "need", "want", "please", "send", "an", "a", "the", "some",
            "water", "extra", "towel", "towels", "pillow", "pillows", "room",
            "clean", "glass", "one", "two", "check", "it", "is", "not",
            "working", "work", "my", "our", "help", "hot", "cold", "ac",
            "air", "conditioner", "staff", "can", "you", "for", "me", "to",
            "in", "have", "would", "like", "no", "yes", "broken", "fix",
            "change", "bedsheet"
    ));

    private final HttpClient httpClient;
    private final LanguageDetector languageDetector;

    public TranslationService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.languageDetector = LanguageDetectorBuilder.fromLanguages(
                Language.ENGLISH,
                Language.HINDI,
                Language.FRENCH,
                Language.SPANISH,
                Language.GERMAN,
                Language.ITALIAN,
                Language.PORTUGUESE,
                Language.ARABIC,
                Language.JAPANESE,
                Language.CHINESE,
                Language.KOREAN,
                Language.RUSSIAN
        ).build();
    }

    /**
     * Step 1: Deterministic Unicode code-point script detection.
     * Inspects actual Unicode code points and ignores whitespace, numbers,
     * and punctuation (including Devanagari Danda U+0964 '।' and U+0965 '॥').
     */
    public String detectScript(String text) throws Exception {
        int kannadaCount = 0;
        int devanagariCount = 0;
        int latinCount = 0;
        int otherCount = 0;

        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);

            if (isIgnoredForScriptDetection(cp)) {
                continue;
            }

            if (cp >= 0x0C80 && cp <= 0x0CFF) {
                kannadaCount++;
            } else if (cp >= 0x0900 && cp <= 0x097F) {
                devanagariCount++;
            } else if (isLatinLetter(cp)) {
                latinCount++;
            } else if (Character.isLetter(cp) || isCombiningMark(cp)) {
                otherCount++;
            }
        }

        if (kannadaCount == 0 && devanagariCount == 0 && latinCount == 0 && otherCount == 0) {
            throw new Exception("Input contains only numbers, whitespace, or punctuation. Please enter a valid request.");
        }

        if (kannadaCount > 0 && devanagariCount == 0 && latinCount == 0 && otherCount == 0) {
            return "Kannada";
        }
        if (devanagariCount > 0 && kannadaCount == 0 && latinCount == 0 && otherCount == 0) {
            return "Devanagari";
        }
        if (latinCount > 0 && kannadaCount == 0 && devanagariCount == 0 && otherCount == 0) {
            return "Latin";
        }
        if (otherCount > 0 && kannadaCount == 0 && devanagariCount == 0 && latinCount == 0) {
            return "Other";
        }

        // Mixed-script sentences
        if (kannadaCount > 0 && latinCount > 0 && devanagariCount == 0) {
            return "Mixed (Kannada + Latin)";
        }
        if (devanagariCount > 0 && latinCount > 0 && kannadaCount == 0) {
            return "Mixed (Devanagari + Latin)";
        }

        // Fallback to whichever script has the highest letter count
        if (kannadaCount >= devanagariCount && kannadaCount >= latinCount) {
            return "Kannada";
        }
        if (devanagariCount >= kannadaCount && devanagariCount >= latinCount) {
            return "Devanagari";
        }
        return "Latin";
    }

    private boolean isIgnoredForScriptDetection(int cp) {
        if (Character.isWhitespace(cp) || Character.isDigit(cp)) {
            return true;
        }
        // Explicitly ignore Devanagari Danda (। U+0964) and Double Danda (॥ U+0965)
        if (cp == 0x0964 || cp == 0x0965 || cp == 0x0970) {
            return true;
        }
        int type = Character.getType(cp);
        return type == Character.CONNECTOR_PUNCTUATION
                || type == Character.DASH_PUNCTUATION
                || type == Character.START_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.OTHER_PUNCTUATION
                || type == Character.MATH_SYMBOL
                || type == Character.CURRENCY_SYMBOL
                || type == Character.OTHER_SYMBOL;
    }

    private boolean isLatinLetter(int cp) {
        return (cp >= 0x0041 && cp <= 0x005A)      // A-Z
                || (cp >= 0x0061 && cp <= 0x007A)  // a-z
                || (cp >= 0x00C0 && cp <= 0x024F); // Extended Latin (French/Spanish/German accents)
    }

    private boolean isCombiningMark(int cp) {
        int type = Character.getType(cp);
        return type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
    }

    /**
     * Step 2: Language detection strictly respecting Unicode script priority.
     * 1. Kannada script -> Kannada
     * 2. Devanagari script -> Hindi
     * 3. Mixed-script -> Mixed Kannada-English / Mixed Hindi-English
     * 4. Latin script -> English vs Hinglish vs Roman Kannada vs Mixed vs Secondary
     */
    public String detectLanguageLabel(String text, String inputScript) {
        if ("Kannada".equals(inputScript)) {
            return "Kannada";
        }
        if ("Devanagari".equals(inputScript)) {
            return "Hindi";
        }
        if ("Mixed (Kannada + Latin)".equals(inputScript)) {
            return "Mixed Kannada-English";
        }
        if ("Mixed (Devanagari + Latin)".equals(inputScript)) {
            return "Mixed Hindi-English";
        }
        if ("Other".equals(inputScript)) {
            Language detected = languageDetector.detectLanguageOf(text);
            if (detected == null || detected == Language.UNKNOWN) {
                return "Ambiguous";
            }
            return formatLinguaName(detected);
        }

        // Latin script: check Romanized Hindi (Hinglish), Roman Kannada, Mixed forms, and English
        String[] words = text.toLowerCase().replaceAll("[^a-z\\s]", " ").trim().split("\\s+");
        int hindiScore = 0;
        int kannadaScore = 0;
        int englishScore = 0;

        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (HINGLISH_WORDS.contains(word)) {
                hindiScore++;
            }
            if (ROMAN_KANNADA_WORDS.contains(word)) {
                kannadaScore++;
            }
            if (ENGLISH_WORDS.contains(word)) {
                englishScore++;
            }
        }

        if (hindiScore > 0 && kannadaScore == 0) {
            if (englishScore >= 3) {
                return "Mixed Hindi-English";
            }
            return "Hinglish";
        }

        if (kannadaScore > 0 && hindiScore == 0) {
            if (englishScore > kannadaScore || englishScore >= 3) {
                return "Mixed Kannada-English";
            }
            return "Roman Kannada";
        }

        if (hindiScore > 0 && kannadaScore > 0) {
            if (hindiScore > kannadaScore + 1) {
                return "Hinglish";
            }
            if (kannadaScore > hindiScore + 1) {
                return "Roman Kannada";
            }
            return "Ambiguous";
        }

        if (words.length == 1 && englishScore == 0) {
            return "Ambiguous";
        }

        SortedMap<Language, Double> confidences = languageDetector.computeLanguageConfidenceValues(text);
        if (confidences.isEmpty()) {
            return "Ambiguous";
        }

        Map.Entry<Language, Double> topEntry = confidences.entrySet().iterator().next();
        Language topLanguage = topEntry.getKey();
        double topConfidence = topEntry.getValue();

        if (topLanguage == Language.ENGLISH) {
            if (englishScore >= 2 || topConfidence >= 0.65) {
                return "English";
            }
            return "Ambiguous";
        }

        if (topConfidence >= 0.65) {
            return formatLinguaName(topLanguage);
        }

        return "Ambiguous";
    }

    /**
     * Step 3: Translates the guest's request into English using MyMemory.
     */
    public String translateToEnglish(String text, String detectedLanguage, String inputScript) throws Exception {
        if ("English".equalsIgnoreCase(detectedLanguage)) {
            return text;
        }

        String sourceCode = getLanguageCode(detectedLanguage);
        if (sourceCode == null) {
            throw new Exception("Unsupported language for translation: " + detectedLanguage);
        }

        String translated = callMyMemory(text, sourceCode, "en");

        if (translated.equalsIgnoreCase(text.trim()) && "Latin".equals(inputScript)
                && ("hi".equals(sourceCode) || "kn".equals(sourceCode))) {
            String nativeText = transliterateRomanToNative(text, sourceCode);
            if (!nativeText.isEmpty() && !nativeText.equalsIgnoreCase(text.trim())) {
                translated = callMyMemory(nativeText, sourceCode, "en");
            }
        }

        if (translated.equalsIgnoreCase(text.trim())) {
            throw new Exception("Translation service could not translate this " + detectedLanguage + " request into English.");
        }

        return translated;
    }

    /**
     * Step 4: Generates a polite confirmation in the guest's language and script style.
     * - Kannada script (or Mixed Kannada + Latin) -> Kannada script confirmation
     * - Devanagari script (or Mixed Devanagari + Latin) -> Devanagari Hindi confirmation
     * - Hinglish / Latin Mixed Hindi-English -> Romanized Hindi confirmation
     * - Roman Kannada / Latin Mixed Kannada-English -> Roman Kannada confirmation
     */
    public String generateConfirmation(String englishConfirmation, String detectedLanguage, String inputScript) throws Exception {
        if ("English".equalsIgnoreCase(detectedLanguage)) {
            return englishConfirmation;
        }

        String targetCode = getLanguageCode(detectedLanguage);
        if (targetCode == null) {
            throw new Exception("Unsupported language for confirmation: " + detectedLanguage);
        }

        String nativeConfirmation = callMyMemory(englishConfirmation, "en", targetCode);

        boolean hasNativeScript = inputScript != null
                && (inputScript.contains("Devanagari") || inputScript.contains("Kannada"));

        if (!hasNativeScript) {
            if ("Hinglish".equalsIgnoreCase(detectedLanguage)
                    || "Mixed Hindi-English".equalsIgnoreCase(detectedLanguage)) {
                return transliterateDevanagariToRoman(nativeConfirmation);
            }

            if ("Roman Kannada".equalsIgnoreCase(detectedLanguage)
                    || "Mixed Kannada-English".equalsIgnoreCase(detectedLanguage)) {
                return transliterateKannadaToRoman(nativeConfirmation);
            }
        }

        return nativeConfirmation;
    }

    private String callMyMemory(String text, String sourceCode, String targetCode) throws Exception {
        String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);
        String langPair = URLEncoder.encode(sourceCode + "|" + targetCode, StandardCharsets.UTF_8);
        String fullUrl = MYMEMORY_API_URL + "?q=" + encodedText + "&langpair=" + langPair;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new Exception("MyMemory HTTP Error " + response.statusCode() + ".");
        }

        return parseMyMemoryResponse(response.body());
    }

    private String parseMyMemoryResponse(String responseBody) throws Exception {
        JsonObject json;
        try {
            json = JsonParser.parseString(responseBody).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("Invalid JSON response received from MyMemory API.");
        }

        if (json.has("quotaFinished") && !json.get("quotaFinished").isJsonNull()
                && json.get("quotaFinished").getAsBoolean()) {
            throw new Exception("MyMemory free daily translation limit reached. Please try again later.");
        }

        int apiStatus = 200;
        if (json.has("responseStatus") && !json.get("responseStatus").isJsonNull()) {
            apiStatus = json.get("responseStatus").getAsInt();
        }

        if (apiStatus != 200) {
            String details = "Unsupported language or API error.";
            if (json.has("responseDetails") && !json.get("responseDetails").isJsonNull()) {
                details = json.get("responseDetails").getAsString();
            }
            throw new Exception("MyMemory API Error (" + apiStatus + "): " + details);
        }

        if (json.has("matches") && json.get("matches").isJsonArray()) {
            JsonArray matches = json.getAsJsonArray("matches");
            for (JsonElement element : matches) {
                JsonObject matchObj = element.getAsJsonObject();
                if (matchObj.has("created-by") && !matchObj.get("created-by").isJsonNull()
                        && "MT!".equalsIgnoreCase(matchObj.get("created-by").getAsString())
                        && matchObj.has("translation") && !matchObj.get("translation").isJsonNull()) {
                    String mtText = matchObj.get("translation").getAsString().trim();
                    if (!mtText.isEmpty()) {
                        return mtText;
                    }
                }
            }
        }

        if (!json.has("responseData") || json.get("responseData").isJsonNull()) {
            throw new Exception("MyMemory API did not return responseData.");
        }

        JsonObject responseData = json.getAsJsonObject("responseData");
        if (!responseData.has("translatedText") || responseData.get("translatedText").isJsonNull()) {
            throw new Exception("MyMemory API did not return translatedText.");
        }

        String translatedText = responseData.get("translatedText").getAsString().trim();
        if (translatedText.isEmpty()) {
            throw new Exception("MyMemory API returned an empty translation.");
        }

        return translatedText;
    }

    private String transliterateRomanToNative(String text, String sourceCode) {
        try {
            String itc = "hi".equals(sourceCode) ? "hi-t-i0-und" : "kn-t-i0-und";
            String encoded = URLEncoder.encode(text, StandardCharsets.UTF_8);
            String url = TRANSLITERATE_API_URL + "?text=" + encoded + "&itc=" + itc + "&num=1";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonArray root = JsonParser.parseString(response.body()).getAsJsonArray();
                if (root.size() >= 2 && "SUCCESS".equals(root.get(0).getAsString())) {
                    return root.get(1).getAsJsonArray().get(0).getAsJsonArray()
                            .get(1).getAsJsonArray().get(0).getAsString();
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private String transliterateDevanagariToRoman(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String consonant = mapDevanagariConsonant(c);
            if (consonant != null) {
                char next = (i + 1 < text.length()) ? text.charAt(i + 1) : ' ';
                if (next == '\u093C') {
                    consonant = applyDevanagariNukta(c, consonant);
                    i++;
                    next = (i + 1 < text.length()) ? text.charAt(i + 1) : ' ';
                }
                out.append(consonant);
                boolean hasMatraOrHalant = (next == '\u094D') || isDevanagariMatra(next);
                boolean atWordEnd = (next == ' ' || next == '.' || next == ',' || next == '।' || i + 1 >= text.length());
                if (!hasMatraOrHalant && !atWordEnd) {
                    out.append("a");
                }
            } else {
                out.append(mapDevanagariOther(c));
            }
        }
        return capitalizeSentenceStarts(out.toString().replace("।", "."));
    }

    private String transliterateKannadaToRoman(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String consonant = mapKannadaConsonant(c);
            if (consonant != null) {
                out.append(consonant);
                char next = (i + 1 < text.length()) ? text.charAt(i + 1) : ' ';
                boolean hasMatraOrHalant = (next == '\u0CCD') || isKannadaMatra(next);
                if (!hasMatraOrHalant) {
                    out.append("a");
                }
            } else {
                out.append(mapKannadaOther(c));
            }
        }
        return capitalizeSentenceStarts(out.toString());
    }

    private String mapDevanagariConsonant(char c) {
        switch (c) {
            case 'क': return "k"; case 'ख': return "kh"; case 'ग': return "g"; case 'घ': return "gh";
            case 'च': return "ch"; case 'छ': return "chh"; case 'ज': return "j"; case 'झ': return "jh";
            case 'ट': return "t"; case 'ठ': return "th"; case 'ड': return "d"; case 'ढ': return "dh"; case 'ण': return "n";
            case 'त': return "t"; case 'थ': return "th"; case 'द': return "d"; case 'ध': return "dh"; case 'न': return "n";
            case 'प': return "p"; case 'फ': return "ph"; case 'ब': return "b"; case 'भ': return "bh"; case 'म': return "m";
            case 'य': return "y"; case 'र': return "r"; case 'ल': return "l"; case 'व': return "v";
            case 'श': return "sh"; case 'ष': return "sh"; case 'स': return "s"; case 'ह': return "h";
            default: return null;
        }
    }

    private String applyDevanagariNukta(char base, String fallback) {
        if (base == 'फ') return "f";
        if (base == 'ज') return "z";
        if (base == 'ड') return "r";
        if (base == 'ढ') return "rh";
        return fallback;
    }

    private boolean isDevanagariMatra(char c) {
        return c == 'ा' || c == 'ि' || c == 'ी' || c == 'ु' || c == 'ू'
                || c == 'े' || c == 'ै' || c == 'ो' || c == 'ौ' || c == 'ृ' || c == 'ॉ';
    }

    private String mapDevanagariOther(char c) {
        switch (c) {
            case 'अ': return "a"; case 'आ': return "aa"; case 'इ': return "i"; case 'ई': return "ee";
            case 'उ': return "u"; case 'ऊ': return "oo"; case 'ए': return "e"; case 'ऐ': return "ai";
            case 'ओ': return "o"; case 'औ': return "au"; case 'ऋ': return "ri";
            case 'ा': return "a"; case 'ि': return "i"; case 'ी': return "ee"; case 'ु': return "u";
            case 'ू': return "oo"; case 'े': return "e"; case 'ै': return "ai"; case 'ो': return "o";
            case 'ौ': return "au"; case 'ृ': return "ri"; case 'ॉ': return "o";
            case 'ं': return "n"; case 'ँ': return "n"; case 'ः': return "h"; case '्': return "";
            default: return String.valueOf(c);
        }
    }

    private String mapKannadaConsonant(char c) {
        switch (c) {
            case 'ಕ': return "k"; case 'ಖ': return "kh"; case 'ಗ': return "g"; case 'ಘ': return "gh";
            case 'ಚ': return "ch"; case 'ಛ': return "chh"; case 'ಜ': return "j"; case 'ಝ': return "jh";
            case 'ಟ': return "t"; case 'ಠ': return "th"; case 'ಡ': return "d"; case 'ಢ': return "dh"; case 'ಣ': return "n";
            case 'ತ': return "t"; case 'ಥ': return "th"; case 'ದ': return "d"; case 'ಧ': return "dh"; case 'ನ': return "n";
            case 'ಪ': return "p"; case 'ಫ': return "ph"; case 'ಬ': return "b"; case 'ಭ': return "bh"; case 'ಮ': return "m";
            case 'ಯ': return "y"; case 'ರ': return "r"; case 'ಲ': return "l"; case 'ಳ': return "l"; case 'ವ': return "v";
            case 'ಶ': return "sh"; case 'ಷ': return "sh"; case 'ಸ': return "s"; case 'ಹ': return "h";
            default: return null;
        }
    }

    private boolean isKannadaMatra(char c) {
        return c == 'ಾ' || c == 'ಿ' || c == 'ೀ' || c == 'ು' || c == 'ೂ'
                || c == 'ೆ' || c == 'ೇ' || c == 'ೈ' || c == 'ೊ' || c == 'ೋ' || c == 'ೌ' || c == 'ೃ';
    }

    private String mapKannadaOther(char c) {
        switch (c) {
            case 'ಅ': return "a"; case 'ಆ': return "aa"; case 'ಇ': return "i"; case 'ಈ': return "ee";
            case 'ಉ': return "u"; case 'ಊ': return "oo"; case 'ಎ': return "e"; case 'ಏ': return "e";
            case 'ಐ': return "ai"; case 'ಒ': return "o"; case 'ಓ': return "o"; case 'ಔ': return "au";
            case 'ಾ': return "a"; case 'ಿ': return "i"; case 'ೀ': return "ee"; case 'ು': return "u";
            case 'ೂ': return "oo"; case 'ೆ': return "e"; case 'ೇ': return "e"; case 'ೈ': return "ai";
            case 'ೊ': return "o"; case 'ೋ': return "o"; case 'ೌ': return "au"; case 'ೃ': return "ri";
            case 'ಂ': return "n"; case 'ಃ': return "h"; case '್': return "";
            default: return String.valueOf(c);
        }
    }

    private String capitalizeSentenceStarts(String text) {
        StringBuilder sb = new StringBuilder(text.trim());
        boolean capitalizeNext = true;
        for (int i = 0; i < sb.length(); i++) {
            char ch = sb.charAt(i);
            if (capitalizeNext && Character.isLetter(ch)) {
                sb.setCharAt(i, Character.toUpperCase(ch));
                capitalizeNext = false;
            } else if (ch == '.' || ch == '!' || ch == '?') {
                capitalizeNext = true;
            }
        }
        return sb.toString();
    }

    private String formatLinguaName(Language language) {
        String name = language.name().toLowerCase();
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    public String getLanguageCode(String languageLabel) {
        if (languageLabel == null) {
            return null;
        }
        switch (languageLabel.toLowerCase()) {
            case "english":
                return "en";
            case "hindi":
            case "hinglish":
            case "mixed hindi-english":
                return "hi";
            case "kannada":
            case "roman kannada":
            case "mixed kannada-english":
                return "kn";
            case "french":
                return "fr";
            case "spanish":
                return "es";
            case "german":
                return "de";
            case "italian":
                return "it";
            case "portuguese":
                return "pt";
            case "arabic":
                return "ar";
            case "japanese":
                return "ja";
            case "chinese":
                return "zh";
            case "korean":
                return "ko";
            case "russian":
                return "ru";
            default:
                return null;
        }
    }
}
