package comicreader.database;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class DatabaseConnection {

    private static final Logger logger = Logger.getLogger(DatabaseConnection.class.getName());
    
    // Cache the URL so we don't read XML 100 times
    private static final String CONNECTION_URL = loadDatabaseURL();

    // Default fallback if XML fails
    private static final String DEFAULT_URL = "jdbc:sqlite:comics.db";

    /**
     * Loads the URL once at startup.
     */
    private static String loadDatabaseURL() {
        try (InputStream xmlStream = DatabaseConnection.class.getClassLoader().getResourceAsStream("xmlFiles/config.xml")) {
            if (xmlStream == null) {
                logger.warning("config.xml not found. Using default database.");
                return DEFAULT_URL;
            }

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(xmlStream);

            NodeList urlList = document.getElementsByTagName("url");
            if (urlList.getLength() > 0) {
                Element urlElement = (Element) urlList.item(0);
                String url = urlElement.getTextContent().trim();
                logger.info("Database URL loaded: " + url);
                return url;
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error reading XML configuration", e);
        }
        return DEFAULT_URL;
    }

    /**
     * Establishes a database connection.
     */
    public static Connection connect() {
        try {
            // SQLite JDBC Driver auto-registers in modern Java, but this ensures it's found
            // Class.forName("org.sqlite.JDBC"); 

            Connection conn = DriverManager.getConnection(CONNECTION_URL);
            
            // CRITICAL FOR SQLITE: Enable Foreign Keys!
            // By default, SQLite ignores FOREIGN KEY constraints.
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }

            return conn;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to connect to database: " + CONNECTION_URL, e);
            return null;
        }
    }
}