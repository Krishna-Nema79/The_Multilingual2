package hotelconcierge;

/**
 * HotelRequest represents one guest request in the hotel concierge system.
 *
 * OOPS Concept Demonstrated: Encapsulation
 * All variables are private so outside classes access them through public
 * getters and setters.
 */
public class HotelRequest {

    private int requestId;
    private String staffTicket;
    private String guestName;
    private String originalMessage;
    private String detectedLanguage;
    private String inputScript;
    private String translatedMessage;
    private String confirmationMessage;
    private String createdAt;

    /**
     * Constructor used when creating a new guest request before saving to SQLite.
     */
    public HotelRequest(String staffTicket,
                        String guestName,
                        String originalMessage,
                        String detectedLanguage,
                        String inputScript,
                        String translatedMessage,
                        String confirmationMessage) {
        this.staffTicket = staffTicket;
        this.guestName = guestName;
        this.originalMessage = originalMessage;
        this.detectedLanguage = detectedLanguage;
        this.inputScript = inputScript;
        this.translatedMessage = translatedMessage;
        this.confirmationMessage = confirmationMessage;
    }

    /**
     * Constructor used when loading an existing request from SQLite.
     */
    public HotelRequest(int requestId,
                        String staffTicket,
                        String guestName,
                        String originalMessage,
                        String detectedLanguage,
                        String inputScript,
                        String translatedMessage,
                        String confirmationMessage,
                        String createdAt) {
        this.requestId = requestId;
        this.staffTicket = staffTicket;
        this.guestName = guestName;
        this.originalMessage = originalMessage;
        this.detectedLanguage = detectedLanguage;
        this.inputScript = inputScript;
        this.translatedMessage = translatedMessage;
        this.confirmationMessage = confirmationMessage;
        this.createdAt = createdAt;
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public String getStaffTicket() {
        return staffTicket;
    }

    public void setStaffTicket(String staffTicket) {
        this.staffTicket = staffTicket;
    }

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }

    public String getOriginalMessage() {
        return originalMessage;
    }

    public void setOriginalMessage(String originalMessage) {
        this.originalMessage = originalMessage;
    }

    public String getDetectedLanguage() {
        return detectedLanguage;
    }

    public void setDetectedLanguage(String detectedLanguage) {
        this.detectedLanguage = detectedLanguage;
    }

    public String getInputScript() {
        return inputScript;
    }

    public void setInputScript(String inputScript) {
        this.inputScript = inputScript;
    }

    public String getTranslatedMessage() {
        return translatedMessage;
    }

    public void setTranslatedMessage(String translatedMessage) {
        this.translatedMessage = translatedMessage;
    }

    public String getConfirmationMessage() {
        return confirmationMessage;
    }

    public void setConfirmationMessage(String confirmationMessage) {
        this.confirmationMessage = confirmationMessage;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
