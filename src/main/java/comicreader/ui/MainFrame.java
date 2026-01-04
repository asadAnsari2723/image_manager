package comicreader.ui;

import comicreader.model.FileList;
import comicreader.ui.library.FilePanel;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * The Main Window of the Application.
 * It connects the File List (Left) with the Comic Reader (Right).
 * @author zoro2723
 */
public class MainFrame extends JFrame {

    // --- Data ---
    private FileList<File> fileList;

    // --- UI Components ---
    private FilePanel filePanel;       // The Left Sidebar (List of Zips)
    private MyTabbedPane readerTabs;   // The Right Area (Reader Tabs)
    private JSplitPane splitPane;      // The divider between them

    public MainFrame() {
        // 1. Initialize Data
        this.fileList = initializeData();

        // 2. Setup the Window Frame
        setupFrame();

        // 3. Build the UI
        setupComponents();

        // 4. Setup the Menu Bar
        setupMenu();
    }

    private void setupFrame() {
        setTitle("Zoro Comic Reader");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setLocationRelativeTo(null); // Center on screen
        setLayout(new BorderLayout());

        // Save data when closing the window
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveData();
            }
        });
    }

    private void setupComponents() {
        // A. Create the Left Panel (File List)
        filePanel = new FilePanel(fileList);

        // B. Create the Right Panel (Reader Tabs)
        readerTabs = new MyTabbedPane();

        // C. Connect them! 
        // When a file is clicked in FilePanel -> Open it in readerTabs
        filePanel.setTabbedPane(readerTabs);

        // D. Create the Split Pane
        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, filePanel, readerTabs);
        splitPane.setDividerLocation(280); // Width of the sidebar
        splitPane.setOneTouchExpandable(true); // Allows collapsing sidebar

        // E. Add to Frame
        add(splitPane, BorderLayout.CENTER);
    }

    private void setupMenu() {
        JMenuBar menuBar = new JMenuBar();
        
        // --- File Menu ---
        JMenu fileMenu = new JMenu("File");
        
        JMenuItem openItem = new JMenuItem("Open Files...");
        openItem.addActionListener(e -> performOpenFile());
        
        JMenuItem quitItem = new JMenuItem("Quit");
        quitItem.addActionListener(e -> {
            saveData();
            System.exit(0);
        });

        fileMenu.add(openItem);
        fileMenu.addSeparator();
        fileMenu.add(quitItem);
        
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);
    }

    private void performOpenFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("Comic Files (Zip, CBZ)", "zip", "cbz"));
        fileChooser.setDialogTitle("Select Comic Files");
        fileChooser.setMultiSelectionEnabled(true);
        
        // Optional: Start in user directory
        fileChooser.setCurrentDirectory(new File(System.getProperty("user.home")));

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File[] selectedFiles = fileChooser.getSelectedFiles();
            
            // 1. Add to Data List
            fileList.addAll(selectedFiles);
            
            // 2. Update UI and Start Background Processing
            // This calls the logic we wrote in FilePanel.java
            filePanel.addFiles(); 
        }
    }

    // --- Persistence (Load/Save) ---

    @SuppressWarnings("unchecked")
    private FileList<File> initializeData() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream("fileList.dat"))) {
            FileList<File> list = (FileList<File>) ois.readObject();
            System.out.println("FileList loaded successfully.");
            return list;
        } catch (Exception e) {
            System.out.println("No previous file list found. Starting new.");
            return new FileList<>(); // Return empty list if first run
        }
    }

    private void saveData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("fileList.dat"))) {
            oos.writeObject(fileList);
            System.out.println("FileList saved successfully.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}