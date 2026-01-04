package comicreader.model;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.swing.SwingUtilities;
import comicreader.service.cache.ThumbnailCacheManager;
import comicreader.service.image.ComicPageLoader;

public class ImagePreviewData {

    private final File file;
    private final List<String> imageNames = new ArrayList<>(); // Only names, light on RAM
    private final ExecutorService loaderPool = Executors.newFixedThreadPool(2); // 2 Threads for loading
    
    // Initializer Callback
    private final Runnable onStructureLoaded;
    
    // State
    private int currentBaseIndex = 0;

    public ImagePreviewData(File file, Runnable onStructureLoaded) {
        this.file = file;
        this.onStructureLoaded = onStructureLoaded;
        
        // 1. Fast Load: Just read the directory structure of the Zip
        new Thread(this::loadZipStructure).start();
    }

    private void loadZipStructure() {
        try (ZipFile zip = new ZipFile(file)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName().toLowerCase();
                if (!entry.isDirectory() && (name.endsWith(".jpg") || name.endsWith(".png") || name.endsWith(".jpeg"))) {
                    imageNames.add(entry.getName());
                }
            }
            // Sort to ensure Page 1 comes before Page 2
            Collections.sort(imageNames); 
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Notify UI that we know how many pages exist
        SwingUtilities.invokeLater(onStructureLoaded);
    }

    /**
     * THE LAZY LOADER: Called by ImagePreviewPanel paintComponent
     * @param absoluteIndex The index of the page (0 to total_pages)
     * @param callback Function to run when image is ready (usually 'repaint()')
     * @return The image if ready, or null if loading.
     */
    public BufferedImage getThumbnail(int absoluteIndex, Runnable callback) {
        if (absoluteIndex < 0 || absoluteIndex >= imageNames.size()) return null;

        String imageName = imageNames.get(absoluteIndex);
        String zipName = file.getName();

        // 1. Check Disk Cache (Fastest)
        BufferedImage cached = ThumbnailCacheManager.loadFromCache(zipName, imageName);
        if (cached != null) return cached;

        // 2. Not in cache? Queue a background load task
        loaderPool.submit(() -> {
            // Load Full Page -> Resize -> Save to Disk -> Callback
            try {
                ComicPageLoader loader = new ComicPageLoader(file); // Temporary loader
                BufferedImage fullPage = loader.loadPage(imageName);
                if (fullPage != null) {
                    BufferedImage thumb = ThumbnailCacheManager.resizeForThumbnail(fullPage);
                    ThumbnailCacheManager.saveToCache(zipName, imageName, thumb);
                    
                    // Tell UI to repaint now that we have the image
                    SwingUtilities.invokeLater(callback);
                }
                loader.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        return null; // Return null for now (UI will show "Loading...")
    }

    // --- Navigation Helpers ---
    public int getTotalPages() { return imageNames.size(); }
    public String getImageName(int index) { return imageNames.get(index); }
    
    public int getImageIndex() { return currentBaseIndex; }
    public void incrementImageIndex(int amount) {
        if (currentBaseIndex + amount < imageNames.size()) currentBaseIndex += amount;
    }
    public void decrementImageIndex(int amount) {
        if (currentBaseIndex - amount >= 0) currentBaseIndex -= amount;
    }
    public void setCurrentImageIndex(int index) { this.currentBaseIndex = index; }
    
    // Used by Single Page Reader to know what to load
    public ImageData getCurrentSnapShot() {
        if (imageNames.isEmpty()) return null;
        return new ImageData(null, imageNames.get(currentBaseIndex));
    }
}