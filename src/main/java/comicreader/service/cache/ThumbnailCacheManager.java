package comicreader.service.cache;

import comicreader.config.AppConfig;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class ThumbnailCacheManager {

    private static final String CACHE_DIR
            = AppConfig.get("cache.dir").replace("${user.home}", System.getProperty("user.home"));

    private static final int THUMB_HEIGHT
            = AppConfig.getInt("thumbnail.height");

    private static final String IMAGE_FORMAT
            = AppConfig.get("thumbnail.format");

    /**
     * Tries to load a thumbnail from disk. Returns null if not found.
     */
    public static BufferedImage loadFromCache(String zipName, String imageName) {
        File cacheFile = getCacheFile(zipName, imageName);
        if (cacheFile.exists()) {
            try {
                return ImageIO.read(cacheFile);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return null; // Not cached yet
    }

    /**
     * Saves a generated thumbnail to disk for future use.
     */
    public static void saveToCache(String zipName, String imageName, BufferedImage image) {
        // Run in background to not block UI
        new Thread(() -> {
            try {
                File cacheFile = getCacheFile(zipName, imageName);
                cacheFile.getParentFile().mkdirs(); // Create directories if missing
                ImageIO.write(image, IMAGE_FORMAT, cacheFile);

            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Helper to resize high-res pages into small thumbnails.
     */
    public static BufferedImage resizeForThumbnail(BufferedImage original) {
        int targetHeight = THUMB_HEIGHT;
        double ratio = (double) targetHeight / original.getHeight();
        int targetWidth = (int) (original.getWidth() * ratio);

        BufferedImage resized = new BufferedImage(
                targetWidth,
                targetHeight,
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(original, 0, 0, targetWidth, targetHeight, null);
        g.dispose();

        return resized;
    }

    private static File getCacheFile(String zipName, String imageName) {
        // Clean filename to be safe for file system
        String safeZip = zipName.replaceAll("[^a-zA-Z0-9.-]", "_");
        String safeImg = imageName.replaceAll("[^a-zA-Z0-9.-]", "_");
        return new File(CACHE_DIR + safeZip + "/" + safeImg + ".jpg");
    }
}
