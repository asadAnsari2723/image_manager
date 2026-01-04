package comicreader.service.image;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Handles reading full-resolution pages from the Comic Archive. Includes a
 * simple memory cache.
 */
public class ComicPageLoader implements AutoCloseable {

    private final File file;
    private ZipFile zipRef;
    private final Map<String, BufferedImage> pageCache = new HashMap<>();

    public ComicPageLoader(File file) {
        this.file = file;
    }

    public BufferedImage loadPage(String imageName) {
        // 1. Check Cache
        if (pageCache.containsKey(imageName)) {
            return pageCache.get(imageName);
        }

        // 2. Load from Zip
        try {
            if (zipRef == null) {
                zipRef = new ZipFile(file);
            }

            ZipEntry entry = zipRef.getEntry(imageName);
            if (entry != null) {
                try (InputStream is = zipRef.getInputStream(entry)) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) {
                        // Cache it (Limit this in production apps to avoid OutOfMemoryError)
                        pageCache.put(imageName, img);
                        return img;
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public void close() {
        try {
            if (zipRef != null) {
                zipRef.close();
            }
            pageCache.clear();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
