package hotelconcierge;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * Main class for The Multilingual Hotel Concierge.
 *
 * Prioritizes English, Hindi (Devanagari & Hinglish), and Kannada (Kannada script & Roman Kannada),
 * while also supporting secondary languages such as French, Spanish, and German.
 */
public class Main {

    private static final String ENGLISH_CONFIRMATION =
            "Your request has been received. Our hotel staff will assist you shortly.";

    private final Scanner scanner;
    private final TranslationService translationService;
    private final DatabaseManager databaseManager;

    public Main() {
        this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        this.translationService = new TranslationService();
        this.databaseManager = new DatabaseManager();
    }

    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));

        Main app = new Main();
        app.run();
    }

    public void run() {
        System.out.println("==================================================");
        System.out.println("        THE MULTILINGUAL HOTEL CONCIERGE");
        System.out.println("              Welcome to our hotel.");
        System.out.println("==================================================");

        boolean running = true;

        while (running) {
            printMenu();
            System.out.print("Enter your choice (1-3): ");
            String choice = scanner.nextLine().trim();

            if ("1".equals(choice)) {
                submitGuestRequest();
            } else if ("2".equals(choice)) {
                viewAllSavedRequests();
            } else if ("3".equals(choice)) {
                System.out.println("\nThank you for using The Multilingual Hotel Concierge.");
                System.out.println("Goodbye!");
                running = false;
            } else {
                System.out.println("\n[Invalid choice] Please enter 1, 2, or 3.");
            }
        }
        scanner.close();
    }

    private void printMenu() {
        System.out.println("\n------------------- MAIN MENU --------------------");
        System.out.println("1. Submit Guest Request");
        System.out.println("2. View All Saved Requests");
        System.out.println("3. Exit");
        System.out.println("--------------------------------------------------");
    }

    private void submitGuestRequest() {
        System.out.println("\n--- SUBMIT GUEST REQUEST ---");

        System.out.print("Guest Name: ");
        String guestName = scanner.nextLine().trim();
        if (guestName.isEmpty()) {
            System.out.println("[Error] Guest Name cannot be empty.");
            return;
        }

        System.out.print("Guest Request: ");
        String originalMessage = scanner.nextLine().trim();
        if (originalMessage.isEmpty()) {
            System.out.println("[Error] Guest Request cannot be empty.");
            return;
        }

        while (true) {
            try {
                // Step 1: Detect input script (Latin, Devanagari, Kannada, or Other)
                String inputScript = translationService.detectScript(originalMessage);

                // Step 2: Detect language (including Hinglish, Roman Kannada, and Mixed forms)
                String detectedLanguage = translationService.detectLanguageLabel(originalMessage, inputScript);

                // If text is genuinely ambiguous, ask the user manually instead of guessing English
                if ("Ambiguous".equals(detectedLanguage)) {
                    detectedLanguage = askManualLanguageSelection();
                    if (detectedLanguage == null) {
                        System.out.println("Request cancelled. Returning to main menu.");
                        break;
                    }
                }

                System.out.println("\nContacting translation service...");

                // Step 3: Translate request into English for hotel staff
                String englishTranslation = translationService.translateToEnglish(
                        originalMessage, detectedLanguage, inputScript);

                // Step 4: Generate unique Staff Ticket ID (e.g., HTL-001)
                String ticketId = databaseManager.generateNextTicketId();

                // Step 5: Generate polite confirmation in guest's language and writing style
                String guestConfirmation = translationService.generateConfirmation(
                        ENGLISH_CONFIRMATION, detectedLanguage, inputScript);

                // Step 6: Save in SQLite database
                HotelRequest request = new HotelRequest(
                        ticketId,
                        guestName,
                        originalMessage,
                        detectedLanguage,
                        inputScript,
                        englishTranslation,
                        guestConfirmation
                );

                boolean saved = databaseManager.saveRequest(request);
                displayCompletedRequest(request, saved);
                break;

            } catch (Exception e) {
                System.out.println("\n[Translation Error] " + e.getMessage());
                System.out.println("Please check your internet connection or enter a clear request in a supported language.");
                System.out.print("Do you want to retry? (yes/no): ");
                String retryChoice = scanner.nextLine().trim();
                if (!"yes".equalsIgnoreCase(retryChoice) && !"y".equalsIgnoreCase(retryChoice)) {
                    System.out.println("Request cancelled. Returning to main menu.");
                    break;
                }
            }
        }
    }

    /**
     * Allows manual language selection when an input sentence is genuinely ambiguous.
     */
    private String askManualLanguageSelection() {
        System.out.println("\n[Ambiguous Input] Could not automatically identify the language.");
        System.out.println("Please select the input language:");
        System.out.println("1. English");
        System.out.println("2. Hinglish (Romanized Hindi)");
        System.out.println("3. Roman Kannada");
        System.out.println("4. Hindi (Devanagari)");
        System.out.println("5. Kannada (Kannada Script)");
        System.out.println("6. French / Spanish / German");
        System.out.println("7. Cancel");
        System.out.print("Enter choice (1-7): ");
        String option = scanner.nextLine().trim();

        switch (option) {
            case "1":
                return "English";
            case "2":
                return "Hinglish";
            case "3":
                return "Roman Kannada";
            case "4":
                return "Hindi";
            case "5":
                return "Kannada";
            case "6":
                System.out.print("Enter language name (French / Spanish / German): ");
                String customLang = scanner.nextLine().trim();
                return customLang.isEmpty() ? null : customLang;
            default:
                return null;
        }
    }

    private void displayCompletedRequest(HotelRequest request, boolean saved) {
        System.out.println("\n==================================================");
        System.out.println("Detected Language   : " + request.getDetectedLanguage());
        System.out.println("Input Script        : " + request.getInputScript());
        System.out.println("Original Request    : " + request.getOriginalMessage());
        System.out.println("English Translation : " + request.getTranslatedMessage());

        System.out.println("\n--- INTERNAL STAFF TICKET ---");
        System.out.println("Ticket ID           : " + request.getStaffTicket());
        System.out.println("Guest Name          : " + request.getGuestName());
        System.out.println("Detected Language   : " + request.getDetectedLanguage());
        System.out.println("Original Request    : " + request.getOriginalMessage());
        System.out.println("English Translation : " + request.getTranslatedMessage());

        System.out.println("\n--- GUEST CONFIRMATION ---");
        System.out.println(request.getDetectedLanguage() + " : " + request.getConfirmationMessage());
        System.out.println("==================================================");

        if (saved) {
            System.out.println("[Saved] Request recorded in SQLite database (Request ID: " + request.getRequestId() + ").");
        } else {
            System.out.println("[Warning] Request was processed, but could not be saved to the database.");
        }
    }

    private void viewAllSavedRequests() {
        System.out.println("\n--- ALL SAVED GUEST REQUESTS ---");
        List<HotelRequest> savedRequests = databaseManager.getAllRequests();

        if (savedRequests.isEmpty()) {
            System.out.println("No saved guest requests found in the database.");
            return;
        }

        for (HotelRequest req : savedRequests) {
            System.out.println("\n--------------------------------------------------");
            System.out.println("Request ID          : " + req.getRequestId());
            System.out.println("Ticket ID           : " + req.getStaffTicket());
            System.out.println("Guest Name          : " + req.getGuestName());
            System.out.println("Original Request    : " + req.getOriginalMessage());
            System.out.println("Detected Language   : " + req.getDetectedLanguage());
            System.out.println("Input Script        : " + req.getInputScript());
            System.out.println("English Translation : " + req.getTranslatedMessage());
            System.out.println("Guest Confirmation  : " + req.getConfirmationMessage());
            System.out.println("Request Timestamp   : " + req.getCreatedAt());
        }
        System.out.println("--------------------------------------------------");
    }
}
