package comicreader.ui.viewer;

import comicreader.model.ImageData;
import comicreader.model.ImagePreviewData;
import comicreader.service.image.ComicPageLoader;
import java.awt.CardLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class OpenZipPanel extends JPanel {

    // --- Data & Logic ---
    private final File file;
    private final ComicPageLoader pageLoader;
    private final ImagePreviewData previewData;

    // --- UI Components ---
    private final CardLayout cardLayout;
    private final JPanel cards;
    private PreviewPanel gridView;
    private ReaderPanel readerView;

    public OpenZipPanel(File file) {
        this.file = file;
        this.pageLoader = new ComicPageLoader(file);

        setLayout(new java.awt.BorderLayout());
        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);
        add(cards, java.awt.BorderLayout.CENTER);

        // Make this panel focusable so it catches Key Events
        this.setFocusable(true);
        this.setFocusTraversalKeysEnabled(false); // Allow Tab/Arrows to be caught

        previewData = new ImagePreviewData(file, this::initUI);
    }

    private void initUI() {
        // View 1: Grid
        gridView = new PreviewPanel(previewData, this::loadAndShowCurrentPage);

        // View 2: Reader (Pass the "Back" action to the constructor)
        readerView = new ReaderPanel(() -> showGrid());

        // SETUP CONTROLS (Keyboard & Mouse)
        setupControls();

        cards.add(gridView, "GRID");
        cards.add(readerView, "READER");

        showGrid();
    }

    private void setupControls() {
        // 1. Keyboard Navigation (Arrows + Backspace)
        this.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // Only allow navigation if we are in Reader Mode
                if (!readerView.isShowing()) {
                    return;
                }

                switch (e.getKeyCode()) {
                    case KeyEvent.VK_RIGHT:
                    case KeyEvent.VK_SPACE: // Common binding for next page
                        nextPage();
                        break;
                    case KeyEvent.VK_LEFT:
                        prevPage();
                        break;
                    case KeyEvent.VK_BACK_SPACE:
                    case KeyEvent.VK_ESCAPE:
                        showGrid();
                        break;
                    case KeyEvent.VK_B: // 'B' for Bookmark/Favorite
                        addToFavorites();
                        break;
                }
            }
        });

        // 2. Mouse: Right-click returns to Grid
        readerView.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    showGrid();
                }
            }
        });
    }
// Inside viewerPanelPackage/OpenZipPanel.java
// Add this to OpenZipPanel.java
    public java.io.File getFile() {
        return this.file;
    }
    public void goToPage(int index) {
        // Switch to Reader mode
        previewData.setCurrentImageIndex(index);
        loadAndShowCurrentPage(); 
    }
    private void addToFavorites() {
        int idx = previewData.getImageIndex();
        String imageName = previewData.getImageName(idx);
        File sourceFile = this.file; // The Zip file we are reading

        // Add to Global Manager
       comicreader.model.SelectionManager.getInstance()
                .addImage(sourceFile, imageName, idx);

        // Optional: Show tiny feedback
        //javax.swing.JOptionPane.showMessageDialog(this, "Added to Favorites!");
    }

    // --- Navigation Logic ---
    private void nextPage() {
        int current = previewData.getImageIndex();
        int total = previewData.getTotalPages();

        if (current + 1 < total) {
            previewData.setCurrentImageIndex(current + 1);
            loadAndShowCurrentPage();
        }
    }

    private void prevPage() {
        int current = previewData.getImageIndex();

        if (current - 1 >= 0) {
            previewData.setCurrentImageIndex(current - 1);
            loadAndShowCurrentPage();
        }
    }

    private void loadAndShowCurrentPage() {
        ImageData data = previewData.getCurrentSnapShot();
        if (data != null) {
            // Load full res image from Zip
            java.awt.image.BufferedImage img = pageLoader.loadPage(data.getImageName());
            readerView.setImage(img);

            // Switch view and grab focus for keyboard
            cardLayout.show(cards, "READER");
            this.requestFocusInWindow();
        }
    }

    private void showGrid() {
        // 1. Switch the view
        cardLayout.show(cards, "GRID");

        // 2. Request focus for keyboard navigation
        this.requestFocusInWindow();

        // 3. THE FIX: Wait until the view switch is 100% done, then scroll.
        SwingUtilities.invokeLater(() -> {
            if (gridView != null) {
                gridView.scrollToSelection();
            }
        });
    }

    // Inside OpenZipPanel.java
//    private void showGrid() {
//        cardLayout.show(cards, "GRID");
//        this.requestFocusInWindow();
//        
//        // This will now work perfectly because scrollPane is accessible
//        if (gridView != null) {
//            gridView.scrollToSelection(); 
//        }
//    }
    public void cleanup() {
        if (pageLoader != null) {
            pageLoader.close();
        }
    }

    
}
