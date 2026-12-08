import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class AppTrashManager {

    public static class TrashItem {
        public String id;
        public String originalPath;
        public String fileName;
        public String trashFilePath;
        public long deletedAt;
        public long fileSize;

        public TrashItem(String id, String originalPath, String fileName, String trashFilePath, long deletedAt, long fileSize) {
            this.id = id;
            this.originalPath = originalPath;
            this.fileName = fileName;
            this.trashFilePath = trashFilePath;
            this.deletedAt = deletedAt;
            this.fileSize = fileSize;
        }
    }

    private static File getTrashDir(Context context) {
        File dir = new File(context.getFilesDir(), ".app_trash_storage");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static File getMetadataFile(Context context) {
        return new File(context.getFilesDir(), "trash_metadata.json");
    }

    public static synchronized List<TrashItem> getTrashedItems(Context context) {
        List<TrashItem> list = new ArrayList<>();
        try {
            File meta = getMetadataFile(context);
            if (!meta.exists()) return list;

            String jsonStr = readFile(meta);
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String id = obj.getString("id");
                String originalPath = obj.getString("originalPath");
                String fileName = obj.getString("fileName");
                String trashFilePath = obj.getString("trashFilePath");
                long deletedAt = obj.getLong("deletedAt");
                long fileSize = obj.getLong("fileSize");

                File f = new File(trashFilePath);
                if (f.exists()) {
                    list.add(new TrashItem(id, originalPath, fileName, trashFilePath, deletedAt, fileSize));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public static synchronized boolean moveToTrash(Context context, File file) {
        if (file == null || !file.exists()) return false;
        try {
            String id = String.valueOf(System.currentTimeMillis());
            File trashDir = getTrashDir(context);
            File destFile = new File(trashDir, id + "_" + file.getName());

            long size = file.isDirectory() ? calculateFolderSizeRecursive(file) : file.length();

            boolean success;
            if (file.isDirectory()) {
                success = copyDirectoryRecursive(file, destFile);
                if (success) {
                    success = deleteRecursive(file);
                }
            } else {
                success = copyFile(file, destFile);
                if (success) {
                    boolean originalDeleted = file.delete();
                    if (!originalDeleted) {
                        try {
                            android.net.Uri uri = android.provider.MediaStore.Files.getContentUri("external");
                            String selection = android.provider.MediaStore.Files.FileColumns.DATA + "=?";
                            String[] selectionArgs = new String[]{file.getAbsolutePath()};
                            context.getContentResolver().delete(uri, selection, selectionArgs);
                        } catch (Exception ignored) {
                        }
                    }
                    success = !file.exists();
                }
            }

            if (!success) {
                if (destFile.exists()) {
                    deleteRecursive(destFile);
                }
                return false;
            }

            List<TrashItem> items = getTrashedItems(context);
            items.add(new TrashItem(id, file.getAbsolutePath(), file.getName(), destFile.getAbsolutePath(), System.currentTimeMillis(), size));
            saveMetadata(context, items);

            try {
                android.media.MediaScannerConnection.scanFile(context, new String[]{file.getAbsolutePath()}, null, null);
            } catch (Exception ignored) {
            }

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static synchronized boolean restoreItem(Context context, TrashItem item) {
        File originalFile = new File(item.originalPath);
        File parent = originalFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        return restoreItemToDir(context, item, parent);
    }

    public static synchronized boolean restoreItemToDir(Context context, TrashItem item, File targetDir) {
        try {
            File trashFile = new File(item.trashFilePath);
            if (!trashFile.exists()) return false;

            if (targetDir != null && !targetDir.exists()) {
                targetDir.mkdirs();
            }

            File targetFile = new File(targetDir, item.fileName);
            if (targetFile.exists()) {
                String name = item.fileName;
                String base = name;
                String ext = "";
                int dot = name.lastIndexOf('.');
                if (dot > 0 && trashFile.isFile()) {
                    base = name.substring(0, dot);
                    ext = name.substring(dot);
                }
                targetFile = new File(targetDir, base + "_" + System.currentTimeMillis() + ext);
            }

            boolean restored;
            if (trashFile.isDirectory()) {
                restored = copyDirectoryRecursive(trashFile, targetFile);
                if (restored) {
                    deleteRecursive(trashFile);
                }
            } else {
                restored = copyFile(trashFile, targetFile);
                if (restored) {
                    trashFile.delete();
                }
            }

            if (restored) {
                removeFromMetadata(context, item.id);
                try {
                    android.media.MediaScannerConnection.scanFile(context, new String[]{targetFile.getAbsolutePath()}, null, null);
                } catch (Exception ignored) {
                }
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public static synchronized boolean permanentDelete(Context context, TrashItem item) {
        try {
            File trashFile = new File(item.trashFilePath);
            if (trashFile.exists()) {
                if (trashFile.isDirectory()) {
                    deleteRecursive(trashFile);
                } else {
                    trashFile.delete();
                }
            }
            removeFromMetadata(context, item.id);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static synchronized boolean clearAllTrash(Context context) {
        try {
            List<TrashItem> items = getTrashedItems(context);
            for (TrashItem item : items) {
                File trashFile = new File(item.trashFilePath);
                if (trashFile.exists()) {
                    if (trashFile.isDirectory()) {
                        deleteRecursive(trashFile);
                    } else {
                        trashFile.delete();
                    }
                }
            }
            saveMetadata(context, new ArrayList<>());
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static boolean deleteRecursive(File fileOrDirectory) {
        boolean ok = true;
        if (fileOrDirectory.isDirectory()) {
            File[] files = fileOrDirectory.listFiles();
            if (files != null) {
                for (File child : files) {
                    if (!deleteRecursive(child)) {
                        ok = false;
                    }
                }
            }
        }
        return fileOrDirectory.delete() && ok;
    }

    private static boolean copyDirectoryRecursive(File src, File dest) {
        try {
            if (src.isDirectory()) {
                if (!dest.exists()) {
                    dest.mkdirs();
                }
                String[] children = src.list();
                if (children != null) {
                    for (String child : children) {
                        boolean ok = copyDirectoryRecursive(new File(src, child), new File(dest, child));
                        if (!ok) return false;
                    }
                }
                return true;
            } else {
                return copyFile(src, dest);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static synchronized void removeFromMetadata(Context context, String id) {
        try {
            List<TrashItem> items = getTrashedItems(context);
            items.removeIf(item -> item.id.equals(id));
            saveMetadata(context, items);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static synchronized void saveMetadata(Context context, List<TrashItem> items) {
        try {
            JSONArray array = new JSONArray();
            for (TrashItem item : items) {
                JSONObject obj = new JSONObject();
                obj.put("id", item.id);
                obj.put("originalPath", item.originalPath);
                obj.put("fileName", item.fileName);
                obj.put("trashFilePath", item.trashFilePath);
                obj.put("deletedAt", item.deletedAt);
                obj.put("fileSize", item.fileSize);
                array.put(obj);
            }
            writeFile(getMetadataFile(context), array.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean copyFile(File src, File dest) {
        try (FileInputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[8192];
            int length;
            while ((length = in.read(buf)) > 0) {
                out.write(buf, 0, length);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static String readFile(File file) {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            in.read(data);
            return new String(data, "UTF-8");
        } catch (Exception e) {
            return "[]";
        }
    }

    private static void writeFile(File file, String content) {
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes("UTF-8"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getTrashTotalSize(Context context) {
        File trashDir = getTrashDir(context);
        long totalBytes = calculateFolderSizeRecursive(trashDir);
        return ReadStoagePhone.formatFileSize(totalBytes);
    }

    private static long calculateFolderSizeRecursive(File dir) {
        long size = 0;
        try {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile()) {
                        size += f.length();
                    } else if (f.isDirectory()) {
                        size += calculateFolderSizeRecursive(f);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return size;
    }
}
