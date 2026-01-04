package comicreader.ui.library;

import comicreader.model.SelectionManager;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javax.swing.*;

public class FavoritesPanel extends JPanel {

    private final JPanel contentPanel;
    private final JScrollPane scrollPane;
    private Consumer<SelectionManager.SelectedImage> previewCallback;

    public FavoritesPanel() {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(280, 0)); 
        setBorder(BorderFactory.createTitledBorder("Curated Collections"));

        // 1. Content Area
        contentPanel = new JPanel();
        // BoxLayout.Y_AXIS stacks the "Comic Cards" vertically
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(Color.WHITE);
        
        // 2. Scroll Pane
        scrollPane = new JScrollPane(contentPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        // CRITICAL: Never allow horizontal scrollbar. This forces components to respect width.
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(null);
        
        add(scrollPane, BorderLayout.CENTER);

        // 3. Global Merge Button
        JButton globalExtractBtn = new JButton("Global Merge & Extract");
        globalExtractBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        globalExtractBtn.setBackground(new Color(220, 255, 220)); 
        globalExtractBtn.addActionListener(e -> {
            List<SelectionManager.SelectedImage> allItems = SelectionManager.getInstance().getSelectedImages();
            extractFiles(allItems, "Global_Favorites.zip");
        });
        
        add(globalExtractBtn, BorderLayout.SOUTH);

        // 4. Listen for Data Changes
        SelectionManager.getInstance().setSelectionListener(this::rebuildUI);
    }

    public void setPreviewCallback(Consumer<SelectionManager.SelectedImage> callback) {
        this.previewCallback = callback;
    }

    private void rebuildUI() {
        contentPanel.removeAll();
        
        List<SelectionManager.SelectedImage> allItems = SelectionManager.getInstance().getSelectedImages();
        Map<File, List<SelectionManager.SelectedImage>> grouped = 
            allItems.stream().collect(Collectors.groupingBy(item -> item.sourceZip));

        if (allItems.isEmpty()) {
            JLabel empty = new JLabel("<html><center>No favorites.<br>Press 'B' in Reader.</center></html>");
            empty.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
            empty.setHorizontalAlignment(JLabel.CENTER);
            empty.setAlignmentX(Component.CENTER_ALIGNMENT); // Center in BoxLayout
            contentPanel.add(empty);
        } else {
            for (Map.Entry<File, List<SelectionManager.SelectedImage>> entry : grouped.entrySet()) {
                contentPanel.add(createGroupPanel(entry.getKey(), entry.getValue()));
                contentPanel.add(Box.createVerticalStrut(10));
            }
        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private JPanel createGroupPanel(File sourceZip, List<SelectionManager.SelectedImage> items) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        panel.setBackground(new Color(250, 250, 250));
        
        // IMPORTANT: Prevent panel from expanding infinitely
        panel.setMaximumSize(new Dimension(2000, 10000)); 

        // --- Header ---
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel(sourceZip.getName());
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        
        JPanel headerBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerBtns.setOpaque(false);
        
        JButton groupExtract = new JButton("▼");
        groupExtract.setMargin(new Insets(0,4,0,4));
        groupExtract.addActionListener(e -> {
            String defaultName = sourceZip.getName().replace(".zip", "") + "_Favs.zip";
            extractFiles(items, defaultName);
        });

        JButton groupClear = new JButton("x");
        groupClear.setForeground(Color.RED);
        groupClear.setMargin(new Insets(0,4,0,4));
        groupClear.addActionListener(e -> {
            for (SelectionManager.SelectedImage item : items) SelectionManager.getInstance().removeImage(item);
        });

        headerBtns.add(groupExtract);
        headerBtns.add(Box.createHorizontalStrut(5));
        headerBtns.add(groupClear);

        header.add(title, BorderLayout.CENTER);
        header.add(headerBtns, BorderLayout.EAST);

        // --- Body (The Pages) ---
        // USING FIXED WRAP LAYOUT
        JPanel body = new JPanel(new WrapLayout(FlowLayout.LEFT, 5, 5));
        body.setOpaque(false);
        
        for (SelectionManager.SelectedImage item : items) {
            JLabel tag = new JLabel(" P." + (item.pageIndex + 1) + " ");
            tag.setOpaque(true);
            tag.setBackground(Color.WHITE);
            tag.setBorder(BorderFactory.createLineBorder(Color.GRAY));
            tag.setFont(new Font("Monospaced", Font.PLAIN, 11));
            tag.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));

            tag.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 1) {
                        resetTagColors(body);
                        tag.setBackground(Color.ORANGE);
                        tag.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 2));
                        if (previewCallback != null) previewCallback.accept(item);
                    } else if (e.getClickCount() == 2) {
                        SelectionManager.getInstance().removeImage(item);
                    }
                }
            });
            body.add(tag);
        }

        panel.add(header, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        
        return panel;
    }

    private void resetTagColors(JPanel body) {
        for (Component c : body.getComponents()) {
            if (c instanceof JLabel) {
                c.setBackground(Color.WHITE);
                ((JLabel) c).setBorder(BorderFactory.createLineBorder(Color.GRAY));
            }
        }
    }

    private void extractFiles(List<SelectionManager.SelectedImage> itemsToExtract, String defaultName) {
        if (itemsToExtract.isEmpty()) return;
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(defaultName));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destZip = fc.getSelectedFile();
            new Thread(() -> performExtraction(destZip, itemsToExtract)).start();
        }
    }

    private void performExtraction(File destZip, List<SelectionManager.SelectedImage> items) {
         Map<File, List<SelectionManager.SelectedImage>> groupedByZip = 
            items.stream().collect(Collectors.groupingBy(item -> item.sourceZip));

        byte[] buffer = new byte[4096];
        int successCount = 0;

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(destZip))) {
            for (Map.Entry<File, List<SelectionManager.SelectedImage>> entry : groupedByZip.entrySet()) {
                File sourceFile = entry.getKey();
                if (!sourceFile.exists()) continue;
                try (ZipFile zipFile = new ZipFile(sourceFile)) {
                    for (SelectionManager.SelectedImage imgItem : entry.getValue()) {
                        ZipEntry entryToRead = zipFile.getEntry(imgItem.imageName);
                        if (entryToRead != null) {
                            String safeName = sourceFile.getName().replace(".zip", "") + "_" + imgItem.imageName;
                            zos.putNextEntry(new ZipEntry(safeName));
                            try (InputStream is = zipFile.getInputStream(entryToRead)) {
                                int len;
                                while ((len = is.read(buffer)) > 0) zos.write(buffer, 0, len);
                            }
                            zos.closeEntry();
                            successCount++;
                        }
                    }
                } catch (Exception e) { e.printStackTrace(); }
            }
            final int count = successCount;
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Extracted " + count + " images!"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // --- FIXED WRAP LAYOUT ---
    /**
     * A robust WrapLayout that checks the Parent Container's width
     * if the target component hasn't been sized yet.
     */
    private static class WrapLayout extends FlowLayout {
        public WrapLayout(int align, int hgap, int vgap) { super(align, hgap, vgap); }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension min = layoutSize(target, false);
            min.width -= (getHgap() + 1); // Allow shrinking
            return min;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getWidth();

                // FIX: If width is 0 (initial load), look up the tree to find the sidebar width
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
                
                // Fallback: If absolutely no width found, assume a standard sidebar width (e.g. 250)
                // instead of Integer.MAX_VALUE which causes the overflow bug.
                if (targetWidth == 0) targetWidth = 250; 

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