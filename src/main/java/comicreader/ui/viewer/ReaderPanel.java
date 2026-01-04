package comicreader.ui.viewer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * A powerful Image Viewer with Zoom, Pan, and Rotate capabilities.
 * Uses AffineTransforms for high-performance rendering.
 */
public class ReaderPanel extends JPanel {

    private final ImageCanvas canvas;
    private final Runnable onBackAction;

    public ReaderPanel(Runnable onBackAction) {
        this.onBackAction = onBackAction;
        
        setLayout(new BorderLayout());
        setBackground(Color.BLACK);
        
        // 1. Toolbar (Top)
        add(createToolbar(), BorderLayout.NORTH);

        // 2. The Canvas (Center)
        canvas = new ImageCanvas();
        add(canvas, BorderLayout.CENTER);
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.setBackground(Color.DARK_GRAY);
        
        // Navigation
        JButton backBtn = createButton("← Back", e -> {
            if (onBackAction != null) onBackAction.run();
        });

        // Tools
        JButton fitBtn = createButton("Fit to Screen", e -> canvas.resetView());
        JButton rotateBtn = createButton("Rotate ⟳", e -> canvas.rotateClockwise());
        
        toolbar.add(backBtn);
        toolbar.add(new JSeparator(SwingConstants.VERTICAL));
        toolbar.add(fitBtn);
        toolbar.add(rotateBtn);
        
        return toolbar;
    }

    private JButton createButton(String text, java.awt.event.ActionListener action) {
        JButton btn = new JButton(text);
        btn.setFocusable(false); // Critical for Keyboard Navigation
        btn.addActionListener(action);
        return btn;
    }

    public void setImage(BufferedImage img) {
        canvas.setImage(img);
    }

    // --- The Power Canvas ---
    
        private static class ImageCanvas extends JPanel {
        private BufferedImage image;
        
        // Transform State
        private double zoomFactor = 1.0;
        private double translateX = 0;
        private double translateY = 0;
        private double rotationAngle = 0; // In Radians
        
        // Drag State
        private Point lastMouseDragPoint;

        public ImageCanvas() {
            setBackground(Color.BLACK);
            
            // FIX: Use standard HAND_CURSOR instead of OPEN_HAND_CURSOR
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            
            // Mouse Interaction
            MouseAdapter mouseHandler = new MouseAdapter() {
                @Override
                public void mouseWheelMoved(MouseWheelEvent e) {
                    handleZoom(e);
        }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        lastMouseDragPoint = e.getPoint();
                        // Change to Move Cursor when dragging
                        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    // FIX: Revert to standard HAND_CURSOR
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        handlePan(e);
                    }
                }
            };

            addMouseWheelListener(mouseHandler);
            addMouseListener(mouseHandler);
            addMouseMotionListener(mouseHandler);
        }

        public void setImage(BufferedImage img) {
            this.image = img;
            resetView(); // Auto-fit when loading new page
        }

        /**
         * Resets zoom/pan to fit the image perfectly in the window.
         */
        public void resetView() {
            if (image == null) return;
            
            zoomFactor = 1.0;
            translateX = 0;
            translateY = 0;
            rotationAngle = 0;
            
            // Calculate "Fit to Screen" Scale
            double panelW = getWidth();
            double panelH = getHeight();
            
            // Avoid division by zero
            if (panelW == 0 || panelH == 0) return;

            double scaleX = panelW / image.getWidth();
            double scaleY = panelH / image.getHeight();
            
            // Choose the smaller scale so the whole image fits (Contain)
            zoomFactor = Math.min(scaleX, scaleY);
            
            // Center the image
            double drawnW = image.getWidth() * zoomFactor;
            double drawnH = image.getHeight() * zoomFactor;
            
            translateX = (panelW - drawnW) / 2.0;
            translateY = (panelH - drawnH) / 2.0;

            repaint();
        }

        public void rotateClockwise() {
            rotationAngle += Math.toRadians(90);
            repaint();
        }

        private void handleZoom(MouseWheelEvent e) {
            if (image == null) return;

            double zoomMultiplier = 1.1;
            double oldZoom = zoomFactor;

            if (e.getWheelRotation() < 0) {
                zoomFactor *= zoomMultiplier; // Zoom In
            } else {
                zoomFactor /= zoomMultiplier; // Zoom Out
            }

            // Limit Zoom range
            if (zoomFactor < 0.05) zoomFactor = 0.05;
            if (zoomFactor > 20.0) zoomFactor = 20.0;

            // Zoom relative to Mouse Cursor
            Point2D p = e.getPoint();
            double x = p.getX();
            double y = p.getY();

            // Formula to keep mouse point stable
            translateX = (zoomFactor / oldZoom) * (translateX - x) + x;
            translateY = (zoomFactor / oldZoom) * (translateY - y) + y;

            repaint();
        }

        private void handlePan(MouseEvent e) {
            if (lastMouseDragPoint == null) return;

            int dx = e.getX() - lastMouseDragPoint.x;
            int dy = e.getY() - lastMouseDragPoint.y;

            translateX += dx;
            translateY += dy;

            lastMouseDragPoint = e.getPoint();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image == null) return;

            Graphics2D g2d = (Graphics2D) g;
            
            // High Quality Rendering
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            // Create Transform based on State
            AffineTransform at = new AffineTransform();
            
            // 1. Move to position
            at.translate(translateX, translateY);
            
            // 2. Rotate around the center of the visual viewport
            // To make rotation intuitive, we rotate around the center of the image
            double imgCenterX = (image.getWidth() * zoomFactor) / 2.0;
            double imgCenterY = (image.getHeight() * zoomFactor) / 2.0;
            at.rotate(rotationAngle, imgCenterX / zoomFactor, imgCenterY / zoomFactor);

            // 3. Scale (Zoom)
            at.scale(zoomFactor, zoomFactor);

            // Draw
            g2d.drawImage(image, at, null);
        }
    }
}