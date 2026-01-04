package comicreader.model;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the "Favorite" images selected by the user.
 * Acts as a bridge between Reader/Preview and the Left Panel.
 */
public class SelectionManager {

    private static SelectionManager instance;
    private final List<SelectedImage> selectedImages = new ArrayList<>();
    private Runnable onSelectionChanged; // Callback to update UI

    // Singleton Pattern
    public static SelectionManager getInstance() {
        if (instance == null) instance = new SelectionManager();
        return instance;
    }

    public void setSelectionListener(Runnable listener) {
        this.onSelectionChanged = listener;
    }

    public void addImage(File sourceZip, String imageName, int pageIndex) {
        // Prevent duplicates
        for (SelectedImage item : selectedImages) {
            if (item.sourceZip.equals(sourceZip) && item.imageName.equals(imageName)) {
                return; // Already added
            }
        }
        
        selectedImages.add(new SelectedImage(sourceZip, imageName, pageIndex));
        notifyListener();
    }

    public void removeImage(SelectedImage item) {
        selectedImages.remove(item);
        notifyListener();
    }

    public List<SelectedImage> getSelectedImages() {
        return selectedImages;
    }
    
    public void clearAll() {
        selectedImages.clear();
        notifyListener();
    }

    private void notifyListener() {
        if (onSelectionChanged != null) {
            javax.swing.SwingUtilities.invokeLater(onSelectionChanged);
        }
    }

    // --- Helper Class ---
    public static class SelectedImage {
        public File sourceZip;
        public String imageName;
        public int pageIndex; // For reference

        public SelectedImage(File zip, String name, int index) {
            this.sourceZip = zip;
            this.imageName = name;
            this.pageIndex = index;
        }
        
        @Override
        public String toString() {
            return imageName + " (" + sourceZip.getName() + ")";
        }
    }
}