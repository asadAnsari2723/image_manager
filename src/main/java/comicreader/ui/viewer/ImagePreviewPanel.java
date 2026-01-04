package comicreader.ui.viewer;

import comicreader.model.ImagePreviewData;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

public class ImagePreviewPanel extends JPanel {

    private final int absoluteIndex; 
    private final ImagePreviewData zipData;

    public ImagePreviewPanel(int absoluteIndex, ImagePreviewData zipData) {
        this.absoluteIndex = absoluteIndex;
        this.zipData = zipData;
        setBackground(Color.DARK_GRAY);
        setToolTipText(zipData.getImageName(absoluteIndex));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // Fetch independent image
        BufferedImage img = zipData.getThumbnail(absoluteIndex, this::repaint);

        if (img != null) {
            drawImageConstrained(g, img);
        } else {
            drawMessage(g, "Loading...");
        }
    }

    /**
     * Draws the image SCALED and CENTERED, but strictly INSIDE the border.
     */
    private void drawImageConstrained(Graphics g, BufferedImage img) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // 1. Get the border size (Padding)
        Insets insets = getInsets();
        
        // 2. Calculate the "Safe Area" to draw in
        int safeX = insets.left;
        int safeY = insets.top;
        int safeWidth = getWidth() - (insets.left + insets.right);
        int safeHeight = getHeight() - (insets.top + insets.bottom);

        // Prevent crashes if window is too small
        if (safeWidth <= 0 || safeHeight <= 0) return;

        // 3. Calculate "Fit to Contain" Scale
        double scaleX = (double) safeWidth / img.getWidth();
        double scaleY = (double) safeHeight / img.getHeight();
        double scale = Math.min(scaleX, scaleY);
        
        // 4. Calculate Final Dimensions
        int drawW = (int) (img.getWidth() * scale);
        int drawH = (int) (img.getHeight() * scale);
        
        // 5. Center it within the Safe Area
        int x = safeX + (safeWidth - drawW) / 2;
        int y = safeY + (safeHeight - drawH) / 2;

        // 6. Draw
        g2d.drawImage(img, x, y, drawW, drawH, null);
    }

    private void drawMessage(Graphics g, String msg) {
        g.setColor(Color.LIGHT_GRAY);
        // Center the text simply
        int stringWidth = g.getFontMetrics().stringWidth(msg);
        int x = (getWidth() - stringWidth) / 2;
        int y = getHeight() / 2;
        g.drawString(msg, x, y);
    }
}