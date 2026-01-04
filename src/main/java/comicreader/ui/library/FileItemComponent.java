package comicreader.ui.library;

import comicreader.util.FileItemListener;
import comicreader.database.DatabaseConnection;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.imageio.ImageIO;
import javax.swing.*;

public class FileItemComponent extends JPanel {

    // --- Static Resources (Memory Optimization) ---
    // Load the default icon ONCE, share it across all 1000 items.
    private static final Icon DEFAULT_ICON = loadDefaultIcon();
    
    // --- State ---
    private File file;
    private final FileItemListener listener;
    private boolean isSelected = false;

    // --- UI Components ---
    private final JLabel iconLabel;
    private final JLabel nameLabel;
    private  JProgressBar progressBar;
    
    // --- Constants ---
    private static final int CARD_WIDTH = 150;
    private static final int CARD_HEIGHT = 200; // Taller to fit cover art
    private static final Color SELECTED_COLOR = new Color(200, 230, 255);
    private static final Color HOVER_BORDER_COLOR = new Color(100, 180, 255);

    public FileItemComponent(File file, FileItemListener listener) {
        this.file = file;
        this.listener = listener;

        // 1. Layout & Dimensions
        setLayout(new BorderLayout(5, 5));
        setPreferredSize(new Dimension(CARD_WIDTH, CARD_HEIGHT));
        // Use a compound border: Invisible padding outside, empty border inside
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(Color.WHITE);

        // 2. Top Overlay (Progress + Close)
        // We use a LayeredPane approach or just a simple top panel
        JPanel topPanel = createTopPanel();

        // 3. Center (The Cover Image)
        iconLabel = new JLabel(DEFAULT_ICON, JLabel.CENTER);
        iconLabel.setVerticalAlignment(JLabel.CENTER);
        
        // 4. Bottom (File Name)
        nameLabel = new JLabel(file.getName(), SwingConstants.CENTER);
        nameLabel.setPreferredSize(new Dimension(CARD_WIDTH, 20));
        nameLabel.setToolTipText(file.getName()); // Show full name on hover

        add(topPanel, BorderLayout.NORTH);
        add(iconLabel, BorderLayout.CENTER);
        add(nameLabel, BorderLayout.SOUTH);

        // 5. Interactions
        setupMouseEvents();
        setupContextMenu();

        // 6. ASYNC LOAD: Fetch the real cover from DB
        loadCoverFromDatabase();
    }

    // --- Convenience Methods for Compatibility ---

    public void select() {
        setSelected(true);
    }

    public void deselect() {
        setSelected(false);
    }
    // --- Initialization Helpers ---

    private JPanel createTopPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        
        progressBar = new JProgressBar(0, 100);
        progressBar.setPreferredSize(new Dimension(80, 5));
        progressBar.setVisible(false);
        
        // Assuming CloseButtonPanel is defined elsewhere
        // Using a simple JButton for portability in this example
        JButton closeBtn = new JButton("x");
        closeBtn.setMargin(new Insets(0,0,0,0));
        closeBtn.setPreferredSize(new Dimension(16, 16));
        closeBtn.setFocusable(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.addActionListener(e -> {
            if (listener != null) listener.onRemove(this, file);
        });

        p.add(progressBar, BorderLayout.WEST);
        p.add(closeBtn, BorderLayout.EAST);
        return p;
    }

    private static Icon loadDefaultIcon() {
        // Fallback icon if specific resource is missing
        return UIManager.getIcon("FileView.fileIcon");
    }

    /**
     * CRITICAL: Loads the cover image from SQLite in a background thread.
     * Prevents the UI from stuttering when scrolling.
     */
    private void loadCoverFromDatabase() {
        SwingWorker<ImageIcon, Void> worker = new SwingWorker<>() {
            @Override
            protected ImageIcon doInBackground() throws Exception {
                String sql = "SELECT cover_image FROM zip_files WHERE zip_name = ?";
                
                try (Connection con = DatabaseConnection.connect();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    
                    ps.setString(1, file.getName());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            byte[] imgBytes = rs.getBytes("cover_image");
                            if (imgBytes != null && imgBytes.length > 0) {
                                // Convert bytes to Image
                                ByteArrayInputStream bais = new ByteArrayInputStream(imgBytes);
                                Image img = ImageIO.read(bais);
                                if (img != null) {
                                    // Scale it to fit nicely (e.g. 130px wide)
                                    Image scaled = img.getScaledInstance(130, 180, Image.SCALE_SMOOTH);
                                    return new ImageIcon(scaled);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    // Fail silently, keep default icon
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    ImageIcon result = get();
                    if (result != null) {
                        iconLabel.setIcon(result);
                    }
                } catch (Exception ignored) { }
            }
        };
        worker.execute();
    }

    // --- Interaction Logic ---

    private void setupMouseEvents() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    // Notify Parent (Let the container manage selection state!)
                    // We simply say "I was clicked", parent handles the rest.
                    // For now, we simulate basic toggle:
                    setSelected(!isSelected);
                    
                    if (e.getClickCount() == 2 && listener != null) {
                        listener.onOpen(file);
                    }
                } else if (SwingUtilities.isRightMouseButton(e)) {
                    // Select on right click too
                    setSelected(true);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!isSelected) {
                    setBorder(BorderFactory.createLineBorder(HOVER_BORDER_COLOR, 1));
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!isSelected) {
                    setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
                }
            }
        });
    }

    private void setupContextMenu() {
        JPopupMenu menu = new JPopupMenu();
        
        JMenuItem open = new JMenuItem("Open");
        open.addActionListener(e -> { if(listener!=null) listener.onOpen(file); });
        
        JMenuItem delete = new JMenuItem("Delete");
        delete.addActionListener(e -> performDelete());
        
        menu.add(open);
        menu.addSeparator();
        menu.add(delete);
        
        setComponentPopupMenu(menu);
    }

    // --- File Operations (Safe) ---

    private void performDelete() {
        int choice = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete " + file.getName() + "?", 
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
            
        if (choice == JOptionPane.YES_OPTION) {
            // Do file IO in background
            new Thread(() -> {
                boolean deleted = file.delete();
                SwingUtilities.invokeLater(() -> {
                    if (deleted) {
                        if (listener != null) listener.onRemove(this, file);
                    } else {
                        JOptionPane.showMessageDialog(this, "Could not delete file.");
                    }
                });
            }).start();
        }
    }

    // --- Public API ---

    public void setSelected(boolean selected) {
        this.isSelected = selected;
        if (selected) {
            setBackground(SELECTED_COLOR);
            setBorder(BorderFactory.createLineBorder(Color.BLUE, 2));
        } else {
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        }
        repaint();
    }
    
    public boolean isSelected() { return isSelected; }

    public void setProgress(int value) {
        if (value > 0 && value < 100) {
            progressBar.setVisible(true);
            progressBar.setValue(value);
        } else {
            progressBar.setVisible(false);
        }
    }

    public File getFile() { return file; }
}