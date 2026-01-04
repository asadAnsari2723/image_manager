package comicreader.ui.common;

import comicreader.ui.MyTabbedPane;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.plaf.basic.BasicButtonUI;

/**
 * Component to be used as tabComponent;
 * Contains a JLabel to show the text and a JButton to close the tab.
 */
public class ButtonTabComponent extends JPanel {

    private final JTabbedPane pane;

    public ButtonTabComponent(final JTabbedPane pane) {
        // unset default FlowLayout's gaps
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        
        if (pane == null) {
            throw new NullPointerException("TabbedPane is null");
        }
        this.pane = pane;
        
        setOpaque(false); // Let the tab background show through

        // 1. Create the Title Label
        JLabel label = new JLabel() {
            @Override
            public String getText() {
                int i = pane.indexOfTabComponent(ButtonTabComponent.this);
                if (i != -1) {
                    return pane.getTitleAt(i);
                }
                return null;
            }
        };
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 5));
        
        add(label);
        
        // 2. Add more space between the label and the button
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 5));
        
        // 3. Create the "X" Button
        JButton button = new TabButton();
        add(button);
        
        // 4. Add more space to the top of the component
        setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
    }

    private class TabButton extends JButton implements ActionListener {

        public TabButton() {
            int size = 17;
            setPreferredSize(new Dimension(size, size));
            setToolTipText("Close this tab");
            
            // Make the button look like a flat icon
            setUI(new BasicButtonUI());
            setContentAreaFilled(false);
            setFocusable(false);
            setBorder(BorderFactory.createEtchedBorder());
            setBorderPainted(false);
            
            // Mouse Listener for Hover Effect
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    Component component = e.getComponent();
                    if (component instanceof AbstractButton) {
                        AbstractButton button = (AbstractButton) component;
                        button.setBorderPainted(true);
                    }
                }

                public void mouseExited(MouseEvent e) {
                    Component component = e.getComponent();
                    if (component instanceof AbstractButton) {
                        AbstractButton button = (AbstractButton) component;
                        button.setBorderPainted(false);
                    }
                }
            });
            setRolloverEnabled(true);
            
            // Add the action listener to close the tab
            addActionListener(this);
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int i = pane.indexOfTabComponent(ButtonTabComponent.this);
            if (i != -1) {
                // SPECIAL LOGIC: 
                // Instead of just pane.remove(i), we cast to MyTabbedPane
                // so we can call your closeComic() method which cleans up the ZipFile!
                if (pane instanceof MyTabbedPane) {
                    Component content = pane.getComponentAt(i);
                    ((MyTabbedPane) pane).closeComic(content);
                } else {
                    pane.remove(i);
                }
            }
        }

        // We don't want to update UI for this button
        public void updateUI() {
        }

        // Custom painting for the "X"
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            
            // Shift the image for pressed buttons
            if (getModel().isPressed()) {
                g2.translate(1, 1);
            }
            
            g2.setStroke(new BasicStroke(2));
            g2.setColor(Color.BLACK);
            
            if (getModel().isRollover()) {
                g2.setColor(Color.RED); // Turn red on hover
            }
            
            int delta = 6;
            g2.drawLine(delta, delta, getWidth() - delta - 1, getHeight() - delta - 1);
            g2.drawLine(getWidth() - delta - 1, delta, delta, getHeight() - delta - 1);
            
            g2.dispose();
        }
    }
}