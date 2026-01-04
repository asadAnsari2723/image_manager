package comicreader.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles Database Schema Initialization.
 * Updated for Hybrid Architecture (Cover in DB, Pages on Disk).
 */
public class TableCheck {

    private static final Logger logger = Logger.getLogger(TableCheck.class.getName());

    /**
     * Initializes the database schema.
     * Call this once when the application starts.
     */
    public static void init(Connection conn) {
        createTables(conn);
        // We don't need complex indexes for just one table with a PK
    }

    private static void createTables(Connection conn) {
        // 1. UPDATED: zip_files now stores the cover_image directly
        String createZipFilesTable = """
                CREATE TABLE IF NOT EXISTS zip_files (
                    zip_name TEXT PRIMARY KEY,
                    cover_image BLOB,   -- Stores the single cover thumbnail
                    processed BOOLEAN DEFAULT FALSE,
                    processed_at TIMESTAMP,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                );
                """;

        try (Statement stmt = conn.createStatement()) {
            // Enable Foreign Keys (good practice generally)
            stmt.execute("PRAGMA foreign_keys = ON;");
            
            // Create the main table
            stmt.execute(createZipFilesTable);
            
            logger.info("Database tables checked/created successfully.");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Table creation failed", e);
        }
    }

    /**
     * Standard JDBC way to check if a table exists.
     */
    public static boolean doesTableExist(Connection conn, String tableName) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, tableName, null)) {
                return rs.next();
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to check table existence", e);
            return false;
        }
    }
}