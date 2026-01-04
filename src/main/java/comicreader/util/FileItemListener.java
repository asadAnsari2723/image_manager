package comicreader.util;

import comicreader.ui.library.FileItemComponent;
import java.io.File;

public interface FileItemListener {
    void onOpen(File file);
    void onRemove(FileItemComponent component, File file);
    void onSelectionChanged(FileItemComponent component);
}