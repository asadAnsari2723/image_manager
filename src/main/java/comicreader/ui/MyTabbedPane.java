package comicreader.ui;

import java.awt.Component;
import java.io.File;
import javax.swing.JTabbedPane;
import comicreader.ui.common.ButtonTabComponent;
import comicreader.ui.viewer.OpenZipPanel;

public class MyTabbedPane extends JTabbedPane {

    public MyTabbedPane() {
        super();
        setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT); 
    }

    /**
     * Opens a comic file in a new tab, or switches to it if already open.
     */
    public void openComic(File file) {
        // 1. Check for duplicates
        for (int i = 0; i < getTabCount(); i++) {
            Component c = getComponentAt(i);
            
            // Check against the new OpenZipPanel class
            if (c instanceof OpenZipPanel) {
                OpenZipPanel existingPanel = (OpenZipPanel) c;
                
                // If this file is already open, just switch to it
                if (existingPanel.getFile().equals(file)) {
                    setSelectedIndex(i);
                    return;
                }
            }
        }

        // 2. Create the Clean Controller Panel
        OpenZipPanel newPanel = new OpenZipPanel(file);
        
        // 3. Add Tab
        addTab(file.getName(), newPanel);
        
        // 4. Add Close Button (Standard "X" on tab)
        int index = indexOfComponent(newPanel);
        // Ensure you have the ButtonTabComponent class (I can provide it if missing)
        setTabComponentAt(index, new ButtonTabComponent(this));

        // 5. Switch focus
        setSelectedComponent(newPanel);
        newPanel.requestFocusInWindow();
    }
// Inside MyTabbedPane.java

    public void jumpToPage(File file, int pageIndex) {
        // 1. Find the tab index for this file
        int index = findTabIndex(file);
        
        if (index != -1) {
            // 2. Select the tab
            setSelectedIndex(index);
            
            // 3. Get the component (OpenZipPanel)
            java.awt.Component comp = getComponentAt(index);
            if (comp instanceof OpenZipPanel) {
                OpenZipPanel panel = (OpenZipPanel) comp;
                
                // 4. Instruct it to jump
                panel.goToPage(pageIndex);
            }
        }
    }
    
    /**
     * Helper to find which tab index holds a specific file.
     * Returns -1 if the file is not currently open.
     */
    private int findTabIndex(File file) {
        for (int i = 0; i < getTabCount(); i++) {
            java.awt.Component comp = getComponentAt(i);
            
            // Check if this tab is a Comic Viewer
            if (comp instanceof OpenZipPanel) {
                OpenZipPanel panel = (OpenZipPanel) comp;
                
                // Check if it matches the file we are looking for
                // We use getAbsolutePath() for safety
                if (panel.getFile().getAbsolutePath().equals(file.getAbsolutePath())) {
                    return i;
                }
            }
        }
        return -1;
    }
    /**
     * Safely removes a specific panel and releases memory.
     */
    public void closeComic(Component panel) {
        int index = indexOfComponent(panel);
        if (index != -1) {
            // CRITICAL: Close the ZipFile resource!
            if (panel instanceof OpenZipPanel) {
                ((OpenZipPanel) panel).cleanup();
            }
            
            removeTabAt(index);
        }
    }
}