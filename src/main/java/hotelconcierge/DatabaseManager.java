package hotelconcierge;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DatabaseManager handles all SQLite database operations using JDBC.
 *
 * It keeps existing records safe, ensures the guest_requests table has all
 * required columns (including input_script), generates unique ticket IDs,
 * inserts new requests, and loads all saved requests.
 */
public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:hotel_concierge.db";

    /**
     * Constructor initializes the table and preserves any existing records.
     */
    public DatabaseManager() {
        createTableIfNotExists();
        ensureInputScriptColumnExists();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    /**
     * Creates the single guest_requests table if it does not already exist.
     */
    private void createTableIfNotExists() {
        String sql = "CREATE TABLE IF NOT EXISTS guest_requests ("
                + "request_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "staff_ticket TEXT NOT NULL, "
                + "guest_name TEXT NOT NULL, "
                + "original_message TEXT NOT NULL, "
                + "detected_language TEXT NOT NULL, "
                + "input_script TEXT NOT NULL DEFAULT 'Latin', "
                + "translated_message TEXT NOT NULL, "
                + "confirmation_message TEXT NOT NULL, "
                + "created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))"
                + ")";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.execute();
        } catch (SQLException e) {
            System.out.println("[Error] Could not initialize database: " + e.getMessage());
        }
    }

    /**
     * Upgrades an older guest_requests table safely without deleting existing rows.
     */
    private void ensureInputScriptColumnExists() {
        String checkSql = "PRAGMA table_info(guest_requests)";
        boolean hasInputScript = false;

        try (Connection conn = getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkSql);
             ResultSet rs = checkStmt.executeQuery()) {

            while (rs.next()) {
                String columnName = rs.getString("name");
                if ("input_script".equalsIgnoreCase(columnName)) {
                    hasInputScript = true;
                    break;
                }
            }

            if (!hasInputScript) {
                String alterSql = "ALTER TABLE guest_requests ADD COLUMN input_script TEXT NOT NULL DEFAULT 'Latin'";
                try (PreparedStatement alterStmt = conn.prepareStatement(alterSql)) {
                    alterStmt.execute();
                }
            }
        } catch (SQLException e) {
            System.out.println("[Error] Could not verify database columns: " + e.getMessage());
        }
    }

    /**
     * Generates a unique Staff Ticket ID such as HTL-001, HTL-002, etc.
     */
    public String generateNextTicketId() {
        String sql = "SELECT COALESCE(MAX(request_id), 0) + 1 AS next_id FROM guest_requests";
        int nextNumber = 1;

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                nextNumber = rs.getInt("next_id");
            }
        } catch (SQLException e) {
            System.out.println("[Error] Could not generate ticket ID: " + e.getMessage());
        }

        return String.format("HTL-%03d", nextNumber);
    }

    /**
     * Inserts one completed guest request into SQLite using PreparedStatement.
     */
    public boolean saveRequest(HotelRequest request) {
        if (request == null || request.getGuestName() == null || request.getOriginalMessage() == null
                || request.getTranslatedMessage() == null || request.getStaffTicket() == null) {
            System.out.println("[Error] Cannot save incomplete request.");
            return false;
        }
        String sql = "INSERT INTO guest_requests "
                + "(staff_ticket, guest_name, original_message, detected_language, input_script, translated_message, confirmation_message) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, request.getStaffTicket());
            pstmt.setString(2, request.getGuestName());
            pstmt.setString(3, request.getOriginalMessage());
            pstmt.setString(4, request.getDetectedLanguage());
            pstmt.setString(5, request.getInputScript());
            pstmt.setString(6, request.getTranslatedMessage());
            pstmt.setString(7, request.getConfirmationMessage());

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        request.setRequestId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.out.println("[Error] Could not save request to database: " + e.getMessage());
        }

        return false;
    }

    /**
     * Retrieves all saved guest requests from SQLite using PreparedStatement.
     */
    public List<HotelRequest> getAllRequests() {
        List<HotelRequest> requests = new ArrayList<>();
        String sql = "SELECT request_id, staff_ticket, guest_name, original_message, "
                + "detected_language, input_script, translated_message, confirmation_message, created_at "
                + "FROM guest_requests ORDER BY request_id ASC";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                HotelRequest request = new HotelRequest(
                        rs.getInt("request_id"),
                        rs.getString("staff_ticket"),
                        rs.getString("guest_name"),
                        rs.getString("original_message"),
                        rs.getString("detected_language"),
                        rs.getString("input_script"),
                        rs.getString("translated_message"),
                        rs.getString("confirmation_message"),
                        rs.getString("created_at")
                );
                requests.add(request);
            }
        } catch (SQLException e) {
            System.out.println("[Error] Could not read saved requests: " + e.getMessage());
        }

        return requests;
    }
}
