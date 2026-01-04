package comicreader.ui.library;

import comicreader.util.FileActionListener;
import comicreader.util.FileItemListener;
import comicreader.model.FileList;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

// 1. Implement Scrollable interface
public class RightPanel extends JPanel implements FileItemListener, Scrollable {

    // --- Dependencies ---
    private FileList<? extends File> fileList;
    private final List<FileActionListener> actionListeners = new ArrayList<>();
    
    // --- State ---
    private final List<FileItemComponent> fileComponents = new ArrayList<>();

    // --- Constructor ---
    public RightPanel() {
        // 2. Use the Custom WrapLayout instead of FlowLayout
        setLayout(new WrapLayout(FlowLayout.LEFT, 20, 20)); 
        setBackground(Color.WHITE);

        // Click on blank space = Deselect All
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    deselectAll();
                }
            }
        });
    }

    // --- Data Management ---

    public void setFileList(FileList<? extends File> fileList) {
        this.fileList = fileList;
        refreshView();
    }

    public void refreshView() {
        removeAll();
        fileComponents.clear();

        if (fileList != null) {
            for (File file : fileList.getMainList()) {
                addFileToView(file);
            }
        }
        
        revalidate();
        repaint();
    }

    public void addFileToView(File file) {
        FileItemComponent item = new FileItemComponent(file, this);
        add(item);
        fileComponents.add(item);
        revalidate();
        repaint();
    }

    public FileItemComponent getComponentForFile(File file) {
        for (FileItemComponent item : fileComponents) {
            if (item.getFile().equals(file)) {
                return item;
            }
        }
        return null;
    }

    // --- FileItemListener Implementation ---

    @Override
    public void onOpen(File file) {
        System.out.println("RightPanel: Requesting to open " + file.getName());
        notifyFileOpened(file);
    }

    @Override
    public void onRemove(FileItemComponent component, File file) {
        if (fileList != null) {
            fileList.remove(file);
        }
        
        remove(component);
        fileComponents.remove(component);
        
        revalidate();
        repaint();
    }

    @Override
    public void onSelectionChanged(FileItemComponent component) {
        if (component.isSelected()) {
            for (FileItemComponent item : fileComponents) {
                if (item != component) {
                    item.deselect(); 
                }
            }
        }
    }

    // --- Selection Helpers ---

    public void deselectAll() {
        for (FileItemComponent item : fileComponents) {
            item.deselect();
        }
    }

    // --- Listener Registration ---

    public void addFileActionListener(FileActionListener listener) {
        actionListeners.add(listener);
    }

    private void notifyFileOpened(File file) {
        for (FileActionListener listener : actionListeners) {
            listener.onFileOpened(file);
        }
    }

    // --- Painting (Empty State) ---

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (getComponentCount() == 0) {
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            String message = (fileList == null) ? "Open a Folder or Add Files" : "No Files Loaded";

            Font font = new Font("Segoe UI", Font.BOLD, 24);
            g2d.setFont(font);
            g2d.setColor(Color.LIGHT_GRAY);

            FontMetrics fm = g2d.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(message)) / 2;
            int y = (getHeight() / 2) + fm.getAscent() / 2;

            g2d.drawString(message, x, y);
        }
    }

    // --- SCROLLABLE IMPLEMENTATION (The Magic Fix) ---
    // This forces the panel to match the viewport width, killing the horizontal scrollbar.

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 20; // Scroll speed
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 100;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true; // <--- CRITICAL: Forces layout to wrap!
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false; // Allow vertical scrolling to grow infinitely
    }

    // --- WRAP LAYOUT HELPER CLASS ---
    // Standard Java FlowLayout doesn't calculate height correctly when wrapping.
    // This custom class fixes that calculation.
    private static class WrapLayout extends FlowLayout {
        public WrapLayout(int align, int hgap, int vgap) { super(align, hgap, vgap); }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension min = layoutSize(target, false);
            min.width -= (getHgap() + 1); 
            return min;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getWidth();

                if (targetWidth == 0) {
                    Container parent = target.getParent();
                    while (parent != null) {
                        if (parent.getWidth() > 0) {
                            targetWidth = parent.getWidth();
                            break;
                        }
                        parent = parent.getParent();
                    }
                }
                
                if (targetWidth == 0) targetWidth = Integer.MAX_VALUE;

                int hgap = getHgap();
                int vgap = getVgap();
                Insets insets = target.getInsets();
                int maxwidth = targetWidth - (insets.left + insets.right + hgap * 2);
                
                int dimWidth = 0;
                int dimHeight = 0;
                int rowWidth = 0;
                int rowHeight = 0;

                for (int i = 0; i < target.getComponentCount(); i++) {
                    Component m = target.getComponent(i);
                    if (m.isVisible()) {
                        Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                        if (rowWidth + d.width > maxwidth) {
                            dimWidth = Math.max(dimWidth, rowWidth);
                            dimHeight += rowHeight + vgap;
                            rowWidth = 0;
                            rowHeight = 0;
                        }
                        rowWidth += d.width + hgap;
                        rowHeight = Math.max(rowHeight, d.height);
                    }
                }
                dimWidth = Math.max(dimWidth, rowWidth);
                dimHeight += rowHeight;

                return new Dimension(dimWidth + insets.left + insets.right + hgap * 2,
                                     dimHeight + insets.top + insets.bottom + vgap * 2);
            }
        }
    }
}