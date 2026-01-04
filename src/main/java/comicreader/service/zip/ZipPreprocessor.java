package comicreader.service.zip;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Extract ONLY the cover image from the Zip and save it to the DB.
 * Everything else is handled via Lazy Loading + Disk Cache.
 */
public class ZipPreprocessor implements Runnable {

    private final File file;
    private final Connection connection;
    
    // Fixed thumbnail size for the Library Grid
    private static final int THUMB_WIDTH = 200;
    private static final int THUMB_HEIGHT = 300;

    public ZipPreprocessor(File file, Connection con) {
        this.file = file;
        this.connection = con;
    }

    @Override
    public void run() {
        if (file == null || !file.exists()) return;

        try {
            processZipFile(file);
        } catch (Exception ex) {
            Logger.getLogger(ZipPreprocessor.class.getName()).log(Level.SEVERE, "Error processing " + file.getName(), ex);
        } finally {
            // Close connection safely if it was opened just for this task
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void processZipFile(File zipFile) throws IOException, SQLException {
        String zipName = zipFile.getName();

        // 1. Check if already processed
        if (isZipProcessed(zipName)) {
            return;
        }

        // 2. Open Zip and Find Cover
        try (ZipFile zf = new ZipFile(zipFile)) {
            Enumeration<? extends ZipEntry> entries = zf.entries();

            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName().toLowerCase();

                // Check for valid image extensions
                if (!entry.isDirectory() && (name.endsWith(".jpg") || name.endsWith(".png") || name.endsWith(".jpeg"))) {
                    
                    // FOUND COVER!
                    BufferedImage original = ImageIO.read(zf.getInputStream(entry));
                    
                    if (original != null) {
                        // Resize and Convert to Bytes
                        BufferedImage thumbnail = resizeImage(original, THUMB_WIDTH, THUMB_HEIGHT);
                        byte[] coverBytes = generateByteOfPreview(thumbnail, "jpg");

                        // Save to DB and STOP
                        saveCoverToDB(zipName, coverBytes);
                    }
                    
                    // We found the cover, we don't need to look further.
                    break; 
                }
            }
        }
    }

    // --- Database Operations ---

    private boolean isZipProcessed(String zipName) throws SQLException {
        String sql = "SELECT processed FROM zip_files WHERE zip_name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, zipName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean("processed");
            }
        }
        return false;
    }

    private void saveCoverToDB(String zipName, byte[] coverBytes) {
        // We use INSERT OR REPLACE to handle duplicates or updates safely
        String sql = "INSERT OR REPLACE INTO zip_files (zip_name, cover_image, processed, processed_at) VALUES (?, ?, TRUE, CURRENT_TIMESTAMP)";
        
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, zipName);
            ps.setBytes(2, coverBytes);
            ps.executeUpdate();
            System.out.println("Cover saved for: " + zipName);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- Image Helpers ---

    private BufferedImage resizeImage(BufferedImage originalImage, int width, int height) {
        // Calculate aspect ratio to avoid stretching
        double ratio = (double) width / originalImage.getWidth();
        int newHeight = (int) (originalImage.getHeight() * ratio);
        
        // Use standard height if the calculated one is too tall
        if (newHeight > height) newHeight = height;

        BufferedImage resized = new BufferedImage(width, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = resized.createGraphics();
        
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(originalImage, 0, 0, width, newHeight, null);
        g2d.dispose();
        
        return resized;
    }

    private byte[] generateByteOfPreview(BufferedImage preview, String format) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(preview, format, baos);
            return baos.toByteArray();
        } catch (IOException ex) {
            return new byte[0];
        }
    }
}