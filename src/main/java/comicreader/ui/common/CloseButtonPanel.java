package comicreader.ui.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;

/**
 * A modern, scalable Close Button.
 *
 * @author zoro2723
 */
public class CloseButtonPanel extends JPanel {

    // Constants for styling
    private static final int SIZE = 30;
    private static final Color HOVER_COLOR = new Color(232, 17, 35); // Modern "Windows" Red
    private static final Color NORMAL_ICON_COLOR = new Color(100, 100, 100); // Soft Gray
    private static final Color HOVER_ICON_COLOR = Color.WHITE;
    private final Runnable clickAction;
//    private final FileItemComponent parent;
    private boolean hover = false;

    public CloseButtonPanel(Runnable clickAction) {
//        this.parent = parent;
        this.clickAction = clickAction;
        // Setup Component
        setPreferredSize(new Dimension(SIZE, SIZE));
        setOpaque(false); // Transparent background
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Shows hand icon on hover

        // Add Listener
        // Using MouseAdapter is cleaner than implementing MouseListener (avoids empty methods)
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (clickAction != null) {
                    clickAction.run();
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // 1. Enable smooth edges (Antialiasing)
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 2. Draw Background (Only if hovering)
        if (hover) {
            g2d.setColor(HOVER_COLOR);
            // Draw a circle slightly smaller than the full panel to leave breathing room
            g2d.fillOval(2, 2, w - 4, h - 4);
            g2d.setColor(HOVER_ICON_COLOR); // Switch pen to White for the X
        } else {
            g2d.setColor(NORMAL_ICON_COLOR); // Pen is Gray for the X
        }

        // 3. Draw the "X" Icon
        // We use CAP_ROUND to make the tips of the X look smooth, not square
        g2d.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        int offset = 10; // How far from the edge the X starts (Padding)

        // Line 1: Top-Left to Bottom-Right
        g2d.drawLine(offset, offset, w - offset, h - offset);

        // Line 2: Top-Right to Bottom-Left
        g2d.drawLine(w - offset, offset, offset, h - offset);
    }
}
