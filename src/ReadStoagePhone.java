import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.MediaStore;
import android.provider.Settings;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

public class ReadStoagePhone {

    public static class AppItem {
        public String appName;
        public String packageName;
        public String apkPath;
        public AppItem(String appName, String packageName, String apkPath) {
            this.appName = appName;
            this.packageName = packageName;
            this.apkPath = apkPath;
        }
    }

    public static String GetFreeStorage() {
        File path = Environment.getDataDirectory();
        StatFs stat = new StatFs(path.getPath());
        long freeBytes = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
        double freeGb = freeBytes / (1024.0 * 1024.0 * 1024.0);
        return String.format(Locale.US, "%.2f ГБ", freeGb);
    }
    public static String GetUsedStorage() {
        File path = Environment.getDataDirectory();
        StatFs stat = new StatFs(path.getPath());
        long totalBytes = stat.getBlockCountLong() * stat.getBlockSizeLong();
        long freeBytes = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
        long usedBytes = totalBytes - freeBytes;
        double usedGb = usedBytes / (1024.0 * 1024.0 * 1024.0);
        return String.format(Locale.US, "%.2f ГБ", usedGb);
    }

    public static String GetStorage() {
        File path = Environment.getDataDirectory();
        StatFs stat = new StatFs(path.getPath());
        long blockSize = stat.getBlockSizeLong();
        long totalBlocks = stat.getBlockCountLong();
        long availableBlocks = stat.getAvailableBlocksLong();
        long totalBytes = totalBlocks * blockSize;
        long freeBytes = availableBlocks * blockSize;
        long usedBytes = totalBytes - freeBytes;
        long totalGb = totalBytes / (1024L * 1024L * 1024L);
        long usedGb = usedBytes / (1024L * 1024L * 1024L);
        return String.format(Locale.US, "%d ГБ / %d ГБ", usedGb, totalGb);
    }

    public static String GetStorageProcent(){
        File path = Environment.getDataDirectory();
        StatFs stat = new StatFs(path.getPath());
        long blockSize = stat.getBlockSizeLong();
        long totalBlocks = stat.getBlockCountLong();
        long availableBlocks = stat.getAvailableBlocksLong();
        long totalBytes = totalBlocks * blockSize;
        long freeBytes = availableBlocks * blockSize;
        long usedBytes = totalBytes - freeBytes;
        if (totalBytes <= 0) {
            return "0%";
        }
        double percent = (usedBytes * 100.0) / totalBytes;
        return String.format(Locale.US, "%.1f%%", percent);
    }

    public static int GetStorageProcentInt() {
        File path = Environment.getDataDirectory();
        StatFs stat = new StatFs(path.getPath());
        long blockSize = stat.getBlockSizeLong();
        long totalBlocks = stat.getBlockCountLong();
        long availableBlocks = stat.getAvailableBlocksLong();
        long totalBytes = totalBlocks * blockSize;
        long freeBytes = availableBlocks * blockSize;
        long usedBytes = totalBytes - freeBytes;
        if (totalBytes <= 0) {
            return 0;
        }
        return (int) Math.round((usedBytes * 100.0) / totalBytes);
    }

    public static String formatFileSize(long totalSize) {
        if (totalSize >= 1024L * 1024L * 1024L) {
            double sizeGB = totalSize / (1024.0 * 1024.0 * 1024.0);
            return String.format(Locale.US, "%.1f ГБ", sizeGB);
        } else if (totalSize >= 1024L * 1024L) {
            double sizeMB = totalSize / (1024.0 * 1024.0);
            return String.format(Locale.US, "%.1f МБ", sizeMB);
        } else {
            double sizeKB = totalSize / 1024.0;
            return String.format(Locale.US, "%.1f КБ", sizeKB);
        }
    }

    public static String ImageSize(Context context) {
        long totalSize = 0;
        Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Images.Media.SIZE};
        try (Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null) {
                int sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE);
                while (cursor.moveToNext()) {
                    totalSize += cursor.getLong(sizeColumn);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return formatFileSize(totalSize);
    }

    public static String VideoSize(Context context) {
        long totalSize = 0;
        Uri uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Video.Media.SIZE};
        try (Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null) {
                int sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE);
                while (cursor.moveToNext()) {
                    totalSize += cursor.getLong(sizeColumn);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return formatFileSize(totalSize);
    }

    public static String SD_Card(Context context) {
        try {
            File[] externalFilesDirs = androidx.core.content.ContextCompat.getExternalFilesDirs(context, null);
            File sdCard = null;
            for (File file : externalFilesDirs) {
                if (file != null) {
                    String absolutePath = file.getAbsolutePath();
                    if (!absolutePath.contains("emulated") && Environment.isExternalStorageRemovable(file)) {
                        sdCard = file;
                        break;
                    }
                }
            }

            if (sdCard == null) {
                return "Не определено";
            }

            String path = sdCard.getAbsolutePath();
            int idx = path.indexOf("/Android/");
            if (idx != -1) {
                path = path.substring(0, idx);
            }
            File rootFile = new File(path);

            StatFs stat = new StatFs(rootFile.getPath());
            long blockSize = stat.getBlockSizeLong();
            long totalBlocks = stat.getBlockCountLong();
            long availableBlocks = stat.getAvailableBlocksLong();

            if (totalBlocks <= 0) {
                return "Не определено";
            }

            long totalBytes = totalBlocks * blockSize;
            long freeBytes = availableBlocks * blockSize;
            long usedBytes = totalBytes - freeBytes;

            long totalGb = totalBytes / (1024L * 1024L * 1024L);
            long usedGb = usedBytes / (1024L * 1024L * 1024L);

            return String.format(Locale.US, "%d ГБ / %d ГБ", usedGb, totalGb);
        } catch (Exception e) {
            e.printStackTrace();
            return "Не поддерживает";
        }
    }

    public static String AudioSize(Context context) {
        long totalSize = 0;
        Map<String, Long> sizeMap = new HashMap<>();

        try {
            Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            String[] projection = {MediaStore.Audio.Media.SIZE, MediaStore.Audio.Media.DATA};
            try (Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null)) {
                if (cursor != null) {
                    int sizeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE);
                    int dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA);
                    while (cursor.moveToNext()) {
                        long size = sizeColumn != -1 ? cursor.getLong(sizeColumn) : 0;
                        String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                        if (data != null) {
                            File f = new File(data);
                            if (f.exists() && f.isFile()) {
                                sizeMap.put(f.getAbsolutePath(), size);
                            }
                        } else if (size > 0) {
                            totalSize += size;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            Uri uri = MediaStore.Files.getContentUri("external");
            String[] projection = {MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.DISPLAY_NAME};
            String selection = MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE +
                    " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO;
            try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, null, null)) {
                if (cursor != null) {
                    int sizeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE);
                    int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                    int nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
                    while (cursor.moveToNext()) {
                        long size = sizeColumn != -1 ? cursor.getLong(sizeColumn) : 0;
                        String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                        String name = nameColumn != -1 ? cursor.getString(nameColumn) : null;
                        if (data != null && size > 0) {
                            File f = new File(data);
                            if (f.exists() && f.isFile() && isAudioExtension(name != null ? name : data)) {
                                sizeMap.put(f.getAbsolutePath(), size);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        for (long size : sizeMap.values()) {
            totalSize += size;
        }

        return formatFileSize(totalSize);
    }

    private static boolean isAudioExtension(String pathOrName) {
        String lower = pathOrName.toLowerCase(Locale.US);
        return lower.endsWith(".mp3") || lower.endsWith(".wav") ||
                lower.endsWith(".ogg") || lower.endsWith(".flac") ||
                lower.endsWith(".m4a") || lower.endsWith(".aac") ||
                lower.endsWith(".opus") || lower.endsWith(".oga") ||
                lower.endsWith(".amr") || lower.endsWith(".awb") ||
                lower.endsWith(".wma") || lower.endsWith(".aiff") ||
                lower.endsWith(".aif") || lower.endsWith(".aifc") ||
                lower.endsWith(".au") || lower.endsWith(".snd") ||
                lower.endsWith(".weba") || lower.endsWith(".3ga") ||
                lower.endsWith(".mp2") || lower.endsWith(".mpa") ||
                lower.endsWith(".ac3") || lower.endsWith(".eac3") ||
                lower.endsWith(".ec3") || lower.endsWith(".dts") ||
                lower.endsWith(".mka") || lower.endsWith(".ape") ||
                lower.endsWith(".alac") || lower.endsWith(".wv") ||
                lower.endsWith(".tta") || lower.endsWith(".tak") ||
                lower.endsWith(".mpc") || lower.endsWith(".mp+") ||
                lower.endsWith(".mpp") || lower.endsWith(".dsf") ||
                lower.endsWith(".dff") || lower.endsWith(".shn");
    }

    public static String DocumentSize(Context context) {
        long totalSize = 0;
        Uri uri = MediaStore.Files.getContentUri("external");
        String[] projection = {MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.DISPLAY_NAME, MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.MIME_TYPE};
        String selection = MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE + " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO + " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO;
        try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, null, null)) {
            if (cursor != null) {
                int sizeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE);
                int nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
                int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                int mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE);
                while (cursor.moveToNext()) {
                    long size = sizeColumn != -1 ? cursor.getLong(sizeColumn) : 0;
                    String name = nameColumn != -1 ? cursor.getString(nameColumn) : null;
                    String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                    String mime = mimeColumn != -1 ? cursor.getString(mimeColumn) : null;
                    if (isDocumentFile(name, data, mime)) {
                        totalSize += size;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return formatFileSize(totalSize);
    }

    public static String ApkSize(Context context) {
        long totalSize = 0;
        Uri uri = MediaStore.Files.getContentUri("external");
        String[] projection = {MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.DISPLAY_NAME, MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.MIME_TYPE};
        String selection = MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE + " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO + " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO;
        try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, null, null)) {
            if (cursor != null) {
                int sizeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE);
                int nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
                int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                int mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE);
                while (cursor.moveToNext()) {
                    long size = sizeColumn != -1 ? cursor.getLong(sizeColumn) : 0;
                    String name = nameColumn != -1 ? cursor.getString(nameColumn) : null;
                    String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                    String mime = mimeColumn != -1 ? cursor.getString(mimeColumn) : null;
                    if (isApkFile(name, data, mime)) {
                        totalSize += size;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return formatFileSize(totalSize);
    }

    public static String SystemSize() {
        long totalSystemBytes = 0;
        String[] systemPaths = {
                Environment.getRootDirectory().getAbsolutePath(),
                "/vendor",
                "/system_ext",
                "/product",
                "/odm"
        };
        java.util.Set<String> processedPartitions = new java.util.HashSet<>();

        for (String pathStr : systemPaths) {
            File path = new File(pathStr);
            if (path.exists()) {
                try {
                    StatFs stat = new StatFs(path.getPath());
                    long blockSize = stat.getBlockSizeLong();
                    long totalBlocks = stat.getBlockCountLong();
                    long availableBlocks = stat.getAvailableBlocksLong();

                    String key = totalBlocks + "_" + blockSize;
                    if (!processedPartitions.contains(key) && totalBlocks > 0) {
                        processedPartitions.add(key);
                        long usedBytes = (totalBlocks - availableBlocks) * blockSize;
                        if (usedBytes <= 0) {
                            usedBytes = totalBlocks * blockSize;
                        }
                        totalSystemBytes += usedBytes;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return formatFileSize(totalSystemBytes);
    }

    public static String calculateAppsCount(Context context) {
        PackageManager pm = context.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        int totalCount = apps.size();
        return String.valueOf(totalCount);
    }

    public static List<AppItem> getInstalledApps(Context context) {
        List<AppItem> list = new ArrayList<>();
        try {
            PackageManager pm = context.getPackageManager();
            List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
            for (ApplicationInfo appInfo : apps) {
                String label = pm.getApplicationLabel(appInfo).toString();
                list.add(new AppItem(label, appInfo.packageName, appInfo.sourceDir));
            }
            list.sort((a1, a2) -> a1.appName.compareToIgnoreCase(a2.appName));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public static List<File> getCategoryFiles(Context context, String category) {
        List<File> list = new ArrayList<>();
        Map<String, File> fileMap = new HashMap<>();
        Uri uri;
        String selection = null;

        if ("Фотографии".equals(category)) {
            uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        } else if ("Видео".equals(category)) {
            uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        } else if ("Аудио".equals(category)) {
            uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        } else {
            uri = MediaStore.Files.getContentUri("external");
            selection = MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE +
                    " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO +
                    " AND " + MediaStore.Files.FileColumns.MEDIA_TYPE + " != " + MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO;
        }

        String[] projection = {
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.DATE_MODIFIED
        };
        String sortOrder = MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC";

        try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, null, sortOrder)) {
            if (cursor != null) {
                int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);

                while (cursor.moveToNext()) {
                    String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                    if (data != null) {
                        File file = new File(data);
                        if (file.exists() && file.isFile() && !file.getName().startsWith(".")) {
                            if ("Документы".equals(category)) {
                                if (isDocumentFile(file.getName(), file.getAbsolutePath(), null)) {
                                    fileMap.put(file.getAbsolutePath(), file);
                                }
                            } else if ("Установочные файлы".equals(category)) {
                                if (isApkFile(file.getName(), file.getAbsolutePath(), null)) {
                                    fileMap.put(file.getAbsolutePath(), file);
                                }
                            } else {
                                fileMap.put(file.getAbsolutePath(), file);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            File root = Environment.getExternalStorageDirectory();
            if (root != null && root.exists()) {
                collectCategoryFilesDiskRecursive(root, category, fileMap, 0, 4);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        list.addAll(fileMap.values());
        list.sort((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));
        return list;
    }

    private static void collectCategoryFilesDiskRecursive(File dir, String category, Map<String, File> fileMap, int currentDepth, int maxDepth) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        String dirName = dir.getName();
        if (dirName.startsWith(".") || dirName.equalsIgnoreCase("Android")) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.getName().startsWith(".")) continue;
            if (file.isFile()) {
                if ("Документы".equals(category)) {
                    if (isDocumentFile(file.getName(), file.getAbsolutePath(), null)) {
                        fileMap.put(file.getAbsolutePath(), file);
                    }
                } else if ("Установочные файлы".equals(category)) {
                    if (isApkFile(file.getName(), file.getAbsolutePath(), null)) {
                        fileMap.put(file.getAbsolutePath(), file);
                    }
                }
            } else if (file.isDirectory() && currentDepth < maxDepth) {
                collectCategoryFilesDiskRecursive(file, category, fileMap, currentDepth + 1, maxDepth);
            }
        }
    }

    private static boolean isApkFile(String displayName, String dataPath, String mimeType) {
        if (displayName != null && isApkExtension(displayName)) {
            return true;
        }
        if (dataPath != null && isApkExtension(dataPath)) {
            return true;
        }
        if (mimeType != null) {
            String lowerMime = mimeType.toLowerCase(Locale.US);
            return lowerMime.contains("vnd.android.package-archive") || lowerMime.contains("octet-stream") || lowerMime.contains("x-debian-package") || lowerMime.contains("x-rpm") || lowerMime.contains("x-msdownload");
        }
        return false;
    }

    private static boolean isApkExtension(String pathOrName) {
        String lower = pathOrName.toLowerCase(Locale.US);
        return lower.endsWith(".apk")
                || lower.endsWith(".aab")
                || lower.endsWith(".apks")
                || lower.endsWith(".xapk")
                || lower.endsWith(".apkm")
                || lower.endsWith(".ipa")
                || lower.endsWith(".exe")
                || lower.endsWith(".deb")
                || lower.endsWith(".rpm")
                || lower.endsWith(".msi")
                || lower.endsWith(".appimage")
                || lower.endsWith(".jar")
                || lower.endsWith(".dex")
                || lower.endsWith(".odex")
                || lower.endsWith(".vdex")
                || lower.endsWith(".oat")
                || lower.endsWith(".elf")
                || lower.endsWith(".run")
                || lower.endsWith(".flatpak")
                || lower.endsWith(".snap")
                || lower.endsWith(".pkg")
                || lower.endsWith(".dmg")
                || lower.endsWith(".appx")
                || lower.endsWith(".msix")
                || lower.endsWith(".msixbundle")
                || lower.endsWith(".appxbundle")
                || lower.endsWith(".com")
                || lower.endsWith(".wasm")
                || lower.endsWith(".war")
                || lower.endsWith(".ear");
    }

    private static boolean isDocumentFile(String displayName, String dataPath, String mimeType) {
        if (displayName != null && isDocumentExtension(displayName)) {
            return true;
        }
        if (dataPath != null && isDocumentExtension(dataPath)) {
            return true;
        }
        if (mimeType != null) {
            String lowerMime = mimeType.toLowerCase(Locale.US);
            return lowerMime.startsWith("text/") || lowerMime.contains("pdf") || lowerMime.contains("msword") || lowerMime.contains("officedocument") || lowerMime.contains("excel") || lowerMime.contains("powerpoint") || lowerMime.contains("rtf") || lowerMime.contains("json") || lowerMime.contains("xml") || lowerMime.contains("csv");
        }
        return false;
    }

    private static boolean isDocumentExtension(String pathOrName) {
        String lower = pathOrName.toLowerCase(Locale.US);
        return lower.endsWith(".pdf") || lower.endsWith(".doc") || lower.endsWith(".docx") || lower.endsWith(".xls") || lower.endsWith(".xlsx") || lower.endsWith(".ppt") || lower.endsWith(".pptx") || lower.endsWith(".txt") || lower.endsWith(".rtf") || lower.endsWith(".csv") || lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".xml") || lower.endsWith(".css") || lower.endsWith(".json") || lower.endsWith(".epub") || lower.endsWith(".odt") || lower.endsWith(".ods") || lower.endsWith(".odp") || lower.endsWith(".cpp") || lower.endsWith(".java") || lower.endsWith(".py") || lower.endsWith(".sh") || lower.endsWith(".kt");
    }

    public static List<File> getTodayFiles(Context context) {
        Map<String, File> fileMap = new HashMap<>();

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long startOfTodayMs = cal.getTimeInMillis();
        long startOfTodaySec = startOfTodayMs / 1000L;

        try {
            Uri uri = MediaStore.Files.getContentUri("external");
            String[] projection = {
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.DATE_MODIFIED
            };
            String selection = MediaStore.Files.FileColumns.SIZE + " > 0 AND " +
                    MediaStore.Files.FileColumns.DATE_MODIFIED + " >= " + startOfTodaySec;
            String sortOrder = MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC";

            try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, null, sortOrder)) {
                if (cursor != null) {
                    int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                    while (cursor.moveToNext()) {
                        String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                        if (data != null) {
                            File file = new File(data);
                            if (file.exists() && file.isFile() && !file.getName().startsWith(".")) {
                                if (file.lastModified() >= startOfTodayMs) {
                                    fileMap.put(file.getAbsolutePath(), file);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        File root = Environment.getExternalStorageDirectory();
        if (root != null && root.exists()) {
            scanUserDirectoryForToday(root, fileMap, 0, 2, startOfTodayMs);
        }

        List<File> todayFiles = new ArrayList<>(fileMap.values());
        todayFiles.sort((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));

        return todayFiles;
    }

    private static void scanUserDirectoryForToday(File dir, Map<String, File> fileMap, int currentDepth, int maxDepth, long startOfTodayMs) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        String dirName = dir.getName();
        if (dirName.startsWith(".") || dirName.equalsIgnoreCase("Android")) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.getName().startsWith(".")) continue;
            if (f.isFile()) {
                if (f.lastModified() >= startOfTodayMs) {
                    fileMap.put(f.getAbsolutePath(), f);
                }
            } else if (f.isDirectory() && currentDepth < maxDepth) {
                scanUserDirectoryForToday(f, fileMap, currentDepth + 1, maxDepth, startOfTodayMs);
            }
        }
    }

    public static List<File> getLatestFiles(Context context, int limit) {
        Map<String, File> fileMap = new HashMap<>();

        try {
            Uri uri = MediaStore.Files.getContentUri("external");
            String[] projection = {
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.DATE_MODIFIED
            };
            String sortOrder = MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC LIMIT " + (limit * 3);
            String selection = MediaStore.Files.FileColumns.SIZE + " > 0";

            try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, null, sortOrder)) {
                if (cursor != null) {
                    int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                    while (cursor.moveToNext()) {
                        String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                        if (data != null) {
                            File file = new File(data);
                            if (file.exists() && file.isFile() && !file.getName().startsWith(".")) {
                                fileMap.put(file.getAbsolutePath(), file);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        File root = Environment.getExternalStorageDirectory();
        if (root != null && root.exists()) {
            scanUserDirectory(root, fileMap, 0, 2);
        }

        List<File> allFiles = new ArrayList<>(fileMap.values());
        allFiles.sort((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));

        if (allFiles.size() > limit) {
            return new ArrayList<>(allFiles.subList(0, limit));
        }
        return allFiles;
    }

    private static void scanUserDirectory(File dir, Map<String, File> fileMap, int currentDepth, int maxDepth) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        String dirName = dir.getName();
        if (dirName.startsWith(".") || dirName.equalsIgnoreCase("Android")) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.getName().startsWith(".")) continue;
            if (f.isFile()) {
                fileMap.put(f.getAbsolutePath(), f);
            } else if (f.isDirectory() && currentDepth < maxDepth) {
                scanUserDirectory(f, fileMap, currentDepth + 1, maxDepth);
            }
        }
    }

    public static String DownloadSize(Context context) {
        long totalSize = 0;
        try {
            File downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (downloadDir != null && downloadDir.exists() && downloadDir.isDirectory()) {
                totalSize = calculateDirectorySizeRecursive(downloadDir);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return formatFileSize(totalSize);
    }

    private static long calculateDirectorySizeRecursive(File dir) {
        long size = 0;
        try {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        size += file.length();
                    } else if (file.isDirectory()) {
                        size += calculateDirectorySizeRecursive(file);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return size;
    }

    private static void collectFilesRecursive(File dir, PriorityQueue<File> pq, int limit) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.getName().startsWith(".")) continue;
            if (file.isDirectory()) {
                collectFilesRecursive(file, pq, limit);
            } else {
                pq.offer(file);
                if (pq.size() > limit) {
                    pq.poll();
                }
            }
        }
    }

    public static List<File> getDownloadFiles(Context context) {
        List<File> list = new ArrayList<>();
        try {
            File downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (downloadDir != null && downloadDir.exists() && downloadDir.isDirectory()) {
                collectFilesInDirectoryRecursive(downloadDir, list);
            }
            list.sort((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private static void collectFilesInDirectoryRecursive(File dir, List<File> list) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.getName().startsWith(".")) continue;
                if (file.isFile()) {
                    list.add(file);
                } else if (file.isDirectory()) {
                    collectFilesInDirectoryRecursive(file, list);
                }
            }
        }
    }

    public static String TreshSizeGet(Context context) {
        return AppTrashManager.getTrashTotalSize(context);
    }

    public static List<File> getTrashedFiles(Context context) {
        List<File> list = new ArrayList<>();
        List<AppTrashManager.TrashItem> items = AppTrashManager.getTrashedItems(context);
        for (AppTrashManager.TrashItem item : items) {
            File f = new File(item.trashFilePath);
            if (f.exists()) {
                list.add(f);
            }
        }
        return list;
    }

    public static List<File> searchFiles(Context context, String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String lowerQuery = query.trim().toLowerCase(Locale.US);
        Map<String, File> fileMap = new HashMap<>();

        try {
            Uri uri = MediaStore.Files.getContentUri("external");
            String[] projection = {
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.DATE_MODIFIED
            };
            String selection = MediaStore.Files.FileColumns.SIZE + " > 0 AND (" +
                    MediaStore.Files.FileColumns.DISPLAY_NAME + " LIKE ? OR " +
                    MediaStore.Files.FileColumns.DATA + " LIKE ?)";
            String[] selectionArgs = {"%" + query + "%", "%" + query + "%"};
            String sortOrder = MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC";

            try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, selectionArgs, sortOrder)) {
                if (cursor != null) {
                    int dataColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                    int nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);

                    while (cursor.moveToNext()) {
                        String data = dataColumn != -1 ? cursor.getString(dataColumn) : null;
                        String name = nameColumn != -1 ? cursor.getString(nameColumn) : null;

                        if (data != null) {
                            File file = new File(data);
                            if (file.exists() && file.isFile() && !file.getName().startsWith(".")) {
                                fileMap.put(file.getAbsolutePath(), file);
                            }
                        } else if (name != null && name.toLowerCase(Locale.US).contains(lowerQuery)) {
                            File file = new File(name);
                            if (file.exists() && file.isFile()) {
                                fileMap.put(file.getAbsolutePath(), file);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        File root = Environment.getExternalStorageDirectory();
        if (root != null && root.exists()) {
            searchUserDirectory(root, fileMap, lowerQuery, 0, 2);
        }

        List<File> searchResults = new ArrayList<>(fileMap.values());
        searchResults.sort((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));

        return searchResults;
    }

    public static class SearchResultItem {
        public String title;
        public String identifier;
        public int defaultIcon;
        public boolean isApp;
        public long lastModified;

        public SearchResultItem(String title, String identifier, int defaultIcon, boolean isApp, long lastModified) {
            this.title = title;
            this.identifier = identifier;
            this.defaultIcon = defaultIcon;
            this.isApp = isApp;
            this.lastModified = lastModified;
        }
    }

    public static List<SearchResultItem> searchFilesAndApps(Context context, String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String lowerQuery = query.trim().toLowerCase(Locale.US);
        List<SearchResultItem> results = new ArrayList<>();

        List<AppItem> installedApps = getInstalledApps(context);
        for (AppItem app : installedApps) {
            if (app.appName != null && app.appName.toLowerCase(Locale.US).contains(lowerQuery)) {
                results.add(new SearchResultItem(app.appName, app.packageName, R.drawable.outline_apk_install_24, true, System.currentTimeMillis()));
            }
        }

        List<File> allFolders = getAllStorageFolders(context);
        for (File folder : allFolders) {
            if (folder.getName().toLowerCase(Locale.US).contains(lowerQuery)) {
                results.add(new SearchResultItem(folder.getName(), folder.getAbsolutePath(), R.drawable.baseline_folder_24, false, folder.lastModified()));
            }
        }

        List<File> files = searchFiles(context, query);
        for (File file : files) {
            int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
            results.add(new SearchResultItem(file.getName(), file.getAbsolutePath(), iconRes, false, file.lastModified()));
        }

        return results;
    }

    private static void searchUserDirectory(File dir, Map<String, File> fileMap, String lowerQuery, int currentDepth, int maxDepth) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        String dirName = dir.getName();
        if (dirName.startsWith(".") || dirName.equalsIgnoreCase("Android")) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.getName().startsWith(".")) continue;
            if (f.isFile()) {
                if (f.getName().toLowerCase(Locale.US).contains(lowerQuery)) {
                    fileMap.put(f.getAbsolutePath(), f);
                }
            } else if (f.isDirectory() && currentDepth < maxDepth) {
                searchUserDirectory(f, fileMap, lowerQuery, currentDepth + 1, maxDepth);
            }
        }
    }

    public static String getDeviceName(Context context) {
        ContentResolver resolver = context.getContentResolver();

        String deviceName = Settings.Global.getString(resolver, Settings.Global.DEVICE_NAME);

        if (deviceName == null || deviceName.trim().isEmpty()) {
            deviceName = Settings.Secure.getString(resolver, "bluetooth_name");
        }

        if (deviceName == null || deviceName.trim().isEmpty()) {
            String manufacturer = Build.MANUFACTURER;
            String model = Build.MODEL;
            if (model.toLowerCase().startsWith(manufacturer.toLowerCase())) {
                return model;
            } else {
                return manufacturer + " " + model;
            }
        }

        return deviceName;
    }

    public static List<File> getAllStorageFolders(Context context) {
        List<File> list = new ArrayList<>();
        try {
            File root = Environment.getExternalStorageDirectory();
            if (root != null && root.exists() && root.isDirectory()) {
                File[] files = root.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.isDirectory()) {
                            list.add(f);
                        }
                    }
                }
            }
            list.sort((f1, f2) -> f1.getName().compareToIgnoreCase(f2.getName()));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

}
