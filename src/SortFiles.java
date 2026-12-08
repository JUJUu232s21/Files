import java.io.File;
import java.util.List;

public class SortFiles {

    public static void sortAZ(List<File> files) {
        if (files == null) return;
        files.sort((f1, f2) -> f1.getName().compareToIgnoreCase(f2.getName()));
    }

    public static void sortNewestFirst(List<File> files) {
        if (files == null) return;
        files.sort((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));
    }

    public static void sortOldestFirst(List<File> files) {
        if (files == null) return;
        files.sort((f1, f2) -> Long.compare(f1.lastModified(), f2.lastModified()));
    }
}
