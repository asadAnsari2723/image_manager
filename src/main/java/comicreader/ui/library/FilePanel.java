package comicreader.ui.library;

import java.awt.BorderLayout;
import java.io.File;
import java.sql.Connection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import comicreader.database.DatabaseConnection;
import comicreader.database.TableCheck;
import comicreader.model.FileList;
import comicreader.service.zip.ZipPreprocessor;
import comicreader.ui.MyTabbedPane;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.*;
import java.util.List;
public class FilePanel extends JPanel {

    // --- Dependencies ---
    private final FileList<? extends File> fileList;

    // --- Components ---
  private FavoritesPanel favoritesPanel;; 
    private RightPanel rightPanel;
    private JScrollPane rightScrollPane;
// 1. Add this field
    private MyTabbedPane tabbedPane;

    // 2. Update setTabbedPane method
    public void setTabbedPane(MyTabbedPane tabbedPane) {
        this.tabbedPane = tabbedPane; // Store reference
        
        rightPanel.addFileActionListener(file -> {
            tabbedPane.openComic(file);
        });

        // CONNECT THE FAVORITES PANEL HERE
        if (favoritesPanel != null) {
            favoritesPanel.setPreviewCallback(selectedItem -> {
                // 1. Open the Comic (or switch to it if already open)
                tabbedPane.openComic(selectedItem.sourceZip);
                
                // 2. Jump to the specific page
                // We need a slight delay to ensure the tab is ready
                SwingUtilities.invokeLater(() -> {
                    tabbedPane.jumpToPage(selectedItem.sourceZip, selectedItem.pageIndex);
                });
            });
        }
    }
    public FilePanel(FileList<? extends File> fileList) {
        super();
        this.fileList = fileList;
        initComponents();
        setupDragAndDrop();
    }

    private void setupDragAndDrop() {
        // We attach the drop target to the ScrollPane so it covers the whole area
        // regardless of how many items are in the RightPanel.
        new DropTarget(rightScrollPane, new DropTargetAdapter() {
            
            @Override
            public void drop(DropTargetDropEvent dtde) {
                try {
                    // 1. Accept the Drop
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    
                    // 2. Get the Dropped Data
                    Transferable transferable = dtde.getTransferable();
                    
                    // 3. Check if it is a list of Files (from Windows Explorer/Finder)
                    if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        
                        @SuppressWarnings("unchecked")
                        List<File> droppedFiles = (List<File>) transferable.getTransferData(DataFlavor.javaFileListFlavor);
                        
                        boolean filesAdded = false;

                        // 4. Process Each File
                        for (File file : droppedFiles) {
                            String name = file.getName().toLowerCase();
                            // Filter for valid extensions
                            if (name.endsWith(".zip") || name.endsWith(".cbz") || name.endsWith(".rar")) {
                          ((FileList<File>) fileList).add(file);
                                filesAdded = true;
                            }
                        }

                        // 5. Trigger the Update Logic (Same as if you used the FileChooser)
                        if (filesAdded) {
                            addFiles(); // <--- Reuse your existing logic!
                        }
                        
                        dtde.dropComplete(true);
                        
                    } else {
                        dtde.rejectDrop();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    dtde.dropComplete(false);
                }
            }
        });
    }
    
    private void initComponents() {
        setLayout(new BorderLayout(5, 10));

        // 1. Left Panel (Placeholder / Sidebar)
        favoritesPanel = new FavoritesPanel();
//        leftPanel.setPreferredSize(new Dimension(150, 0));
//        leftPanel.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));

        // 2. Right Panel (The File Grid)
        rightPanel = new RightPanel();
        rightPanel.setFileList(fileList); 

        // 3. Scroll Pane
        rightScrollPane = new JScrollPane(rightPanel);
        rightScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        // 4. Add to Layout
        add(favoritesPanel, BorderLayout.WEST);
        add(rightScrollPane, BorderLayout.CENTER);
    }


    /**
     * Called when new files are added via FileChooser.
     */
    public void addFiles() {
        // 1. Update the UI (Show blank icons initially)
        rightPanel.refreshView();

        // 2. Process the new files (Extract Covers to DB)
        processNewZips();

        // 3. Clean up the 'newly added' tracking in the list
        fileList.clearNewlyAddedItems();
    }

    private void processNewZips() {
        // 1. Initialize Database Schema (Create 'zip_files' table if missing)
        try (Connection con = DatabaseConnection.connect()) {
            if (con != null) {
                TableCheck.init(con); 
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 2. Start Background Thread Pool
        ExecutorService executor = Executors.newFixedThreadPool(4);

        for (File file : fileList.getNewAddedItems()) {
            
            // Create a fresh connection for each thread
            Connection con = DatabaseConnection.connect();

            // Find the UI component to update when done (Optional, for "Done" status)
            FileItemComponent item = rightPanel.getComponentForFile(file);

            // LOGIC CHANGE: We removed the progress bar callback because 
            // extracting a single cover image is instant.
            
            // NOTE: Ensure your ZipPreprocessor constructor matches this!
            // It should be: public ZipPreprocessor(File file, Connection con)
            ZipPreprocessor processor = new ZipPreprocessor(file, con);
            
            executor.submit(() -> {
                processor.run();
                // Optional: Refresh the specific item in UI when cover is ready
                if (item != null) {
                    SwingUtilities.invokeLater(() -> item.repaint());
                }
            });
        }

        executor.shutdown();
        System.out.println("Background processing started for new files.");
    }

    // --- Getters ---
    public RightPanel getRightPanel() {
        return rightPanel;
    }
}