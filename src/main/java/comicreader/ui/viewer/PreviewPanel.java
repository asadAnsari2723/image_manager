package comicreader.ui.viewer;

import comicreader.model.ImagePreviewData;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;

public class PreviewPanel extends JPanel {

    // --- Configuration ---
    private static final int COLS = 4;
    private static final int GAP = 15;

    // --- Data ---
    private final ImagePreviewData previewData;
    private final Runnable onThumbnailClicked;

    // --- UI Components ---
    private final ScrollableGridPanel gridPanel;
    private final JScrollPane scrollPane; 
    private JLabel statusLabel;
    private JLabel selectionLabel;

    public PreviewPanel(ImagePreviewData previewData, Runnable onThumbnailClicked) {
        super(new BorderLayout());
        this.previewData = previewData;
        this.onThumbnailClicked = onThumbnailClicked;

        // 1. Setup Grid
        gridPanel = new ScrollableGridPanel(new GridLayout(0, COLS, GAP, GAP));
        gridPanel.setBackground(Color.DARK_GRAY);
        gridPanel.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));

        populateGrid();

        // 2. Setup ScrollPane
        scrollPane = new JScrollPane(gridPanel);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        scrollPane.setBorder(null);

        // 3. Status Bar
        JPanel statusBar = createStatusBar();

        add(scrollPane, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    private void populateGrid() {
        int totalPages = previewData.getTotalPages();
        for (int i = 0; i < totalPages; i++) {
            ImagePreviewPanel thumb = new ImagePreviewPanel(i, previewData);
            thumb.setPreferredSize(new Dimension(150, 220)); 
            
            // Set initial border (Gray with Number)
            thumb.setBorder(createThumbBorder(i, false, false));
            
            final int index = i;
            thumb.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    handleSelection(index);
                }
                @Override
                public void mouseEntered(MouseEvent e) {
                    // Hover State: Cyan Border
                    thumb.setBorder(createThumbBorder(index, false, true));
                    selectionLabel.setText(" Hover: " + previewData.getImageName(index) + " ");
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    // Reset to either Selected or Normal state
                    refreshSingleBorder(index);
                    updateStatusText();
                }
            });
            gridPanel.add(thumb);
        }
        
        // Ensure the initial selection is highlighted
        refreshGridVisuals();
    }

    /**
     * Creates a standardized border with the Page Number.
     * Colors change based on state (Selected vs Normal vs Hover).
     */
    private Border createThumbBorder(int index, boolean isSelected, boolean isHover) {
        Color lineColor;
        int thickness;

        if (isHover) {
            lineColor = Color.CYAN;
            thickness = 2;
        } else if (isSelected) {
            lineColor = Color.ORANGE; // Distinct color for selected
            thickness = 3;
        } else {
            lineColor = Color.GRAY;
            thickness = 1;
        }

        // Create the line border
        Border line = BorderFactory.createLineBorder(lineColor, thickness);
        
        // Add the Page Number Title
        TitledBorder title = BorderFactory.createTitledBorder(line, " " + (index + 1) + " ");
        title.setTitleColor(isSelected || isHover ? Color.WHITE : Color.LIGHT_GRAY);
        title.setTitleJustification(TitledBorder.CENTER);
        
        return title;
    }

    /**
     * Refreshes ALL borders in the grid to ensure only one is Orange.
     */
    private void refreshGridVisuals() {
        int selectedIndex = previewData.getImageIndex();
        for (int i = 0; i < gridPanel.getComponentCount(); i++) {
            refreshSingleBorder(i);
        }
    }

    private void refreshSingleBorder(int index) {
        if (index >= 0 && index < gridPanel.getComponentCount()) {
            boolean isSelected = (index == previewData.getImageIndex());
            javax.swing.JComponent comp = (javax.swing.JComponent) gridPanel.getComponent(index);
            comp.setBorder(createThumbBorder(index, isSelected, false));
        }
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setPreferredSize(new Dimension(0, 30));
        bar.setBackground(new Color(40, 40, 40)); 
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

        statusLabel = new JLabel(" Total Pages: " + previewData.getTotalPages());
        statusLabel.setForeground(Color.LIGHT_GRAY);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        selectionLabel = new JLabel(" Ready ");
        selectionLabel.setForeground(Color.WHITE);
        selectionLabel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(selectionLabel, BorderLayout.EAST);
        return bar;
    }

    private void handleSelection(int index) {
        previewData.setCurrentImageIndex(index);
        refreshGridVisuals(); // Update borders immediately
        updateStatusText();
        if (onThumbnailClicked != null) onThumbnailClicked.run();
    }

    private void updateStatusText() {
        int idx = previewData.getImageIndex();
        selectionLabel.setText(" Selected: Page " + (idx + 1));
    }
    
    /**
     * Logic to scroll AND Highlight the image when returning from Reader.
     */
    public void scrollToSelection() {
        SwingUtilities.invokeLater(() -> {
            int idx = previewData.getImageIndex();
            
            // 1. Visual Update (Apply the Orange Border)
            refreshGridVisuals();
            updateStatusText();
            
            if (idx < 0 || idx >= gridPanel.getComponentCount()) return;

            // 2. Scroll Logic
            java.awt.Component comp = gridPanel.getComponent(idx);
            if (!(comp instanceof javax.swing.JComponent)) return;
            
            javax.swing.JComponent target = (javax.swing.JComponent) comp;
            Rectangle bounds = target.getBounds();
            Rectangle viewRect = scrollPane.getViewport().getViewRect();
            
            // Center the item
            int y = bounds.y - (viewRect.height / 2) + (bounds.height / 2);
            int maxY = gridPanel.getHeight() - viewRect.height;
            if (y < 0) y = 0;
            if (y > maxY) y = maxY;

            scrollPane.getViewport().setViewPosition(new java.awt.Point(0, y));
        });
    }

    // --- Helper Class for Width Tracking ---
    private static class ScrollableGridPanel extends JPanel implements Scrollable {
        public ScrollableGridPanel(java.awt.LayoutManager layout) { super(layout); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 100; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; } 
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}