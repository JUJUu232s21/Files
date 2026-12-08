import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ClickFile {

    public interface OnFileDeletedListener {
        void onFileDeleted(File file);
    }

    public interface OnFileRenamedListener {
        void onFileRenamed(File oldFile, File newFile);
    }

    public interface OnFileCopiedListener {
        void onFileCopied(File oldFile, File newFile);
    }

    public static void openFile(Context context, File file) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            boolean isApk = file.getName().toLowerCase(Locale.US).endsWith(".apk");

            if (isApk && !PermissionHelper.checkAndRequestInstallPermission(context)) {
                return;
            }

            Uri uri;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            } else {
                uri = Uri.fromFile(file);
            }

            Intent intent = new Intent(Intent.ACTION_VIEW);
            if (isApk) {
                intent.setDataAndType(uri, "application/vnd.android.package-archive");
            } else {
                String mimeType = getMimeType(file);
                intent.setDataAndType(uri, mimeType);
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);

            Intent chooserIntent = Intent.createChooser(intent, "Открыть файл");
            chooserIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);

            List<ResolveInfo> resInfoList = context.getPackageManager().queryIntentActivities(chooserIntent, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo resolveInfo : resInfoList) {
                String packageName = resolveInfo.activityInfo.packageName;
                context.grantUriPermission(packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            }

            context.startActivity(chooserIntent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Не удалось открыть файл", Toast.LENGTH_SHORT).show();
        }
    }

    public static void shareFile(Context context, File file) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        if (file.isDirectory()) {
            shareFolder(context, file);
            return;
        }

        try {
            Uri uri;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            } else {
                uri = Uri.fromFile(file);
            }

            String mimeType = getMimeType(file);
            if (mimeType.startsWith("text/") || isCodeOrTextExtension(file.getName())) {
                mimeType = "text/plain";
            }

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType(mimeType);
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);

            Intent chooserIntent = Intent.createChooser(shareIntent, "Поделиться файлом");
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(chooserIntent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Не удалось поделиться файлом", Toast.LENGTH_SHORT).show();
        }
    }

    public static boolean isAppPackage(Context context, String pathOrPackage) {
        if (context == null || pathOrPackage == null || pathOrPackage.isEmpty()) return false;
        try {
            context.getPackageManager().getApplicationInfo(pathOrPackage, 0);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void copyFile(Context context, File file) {
        copyFile(context, null, file, null, null);
    }

    public static void copyFile(Context context, View view, File file) {
        copyFile(context, view, file, null, null);
    }

    public static void copyFile(Context context, View view, File file, OnFileCopiedListener listener) {
        copyFile(context, view, file, null, listener);
    }

    public static void copyFile(Context context, View view, File file, File targetDir, OnFileCopiedListener listener) {
        if (context == null) return;
        if (file == null) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        String path = file.getPath();
        if (isAppPackage(context, path)) {
            Toast.makeText(context, "Приложения нельзя копировать!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!file.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isSystemFolder(file)) {
            Toast.makeText(context, "Системные папки нельзя копировать!", Toast.LENGTH_SHORT).show();
            return;
        }

        FileCopyHelper.prepareCopy(context, view, file, targetDir, (success, destFile) -> {
            if (success && listener != null) {
                listener.onFileCopied(file, destFile);
            }
        });
    }

    public static void shareFolder(Context context, File folder) {
        if (folder == null || !folder.exists() || !folder.isDirectory()) {
            Toast.makeText(context, "Папка не найдена", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isSystemFolder(folder)) {
            Toast.makeText(context, "Системными папками нельзя делиться!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            List<File> files = new ArrayList<>();
            collectFilesInFolderRecursive(folder, files);

            if (files.isEmpty()) {
                Toast.makeText(context, "Папка пуста", Toast.LENGTH_SHORT).show();
                return;
            }

            ArrayList<Uri> uris = new ArrayList<>();
            for (File file : files) {
                if (file.isFile()) {
                    Uri uri;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
                    } else {
                        uri = Uri.fromFile(file);
                    }
                    uris.add(uri);
                }
            }

            if (uris.isEmpty()) {
                Toast.makeText(context, "В папке нет файлов для отправки", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent shareIntent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            shareIntent.setType("*/*");
            shareIntent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);

            Intent chooserIntent = Intent.createChooser(shareIntent, "Поделиться папкой");
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(chooserIntent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Не удалось поделиться папкой", Toast.LENGTH_SHORT).show();
        }
    }

    private static void collectFilesInFolderRecursive(File dir, List<File> list) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    list.add(file);
                } else if (file.isDirectory()) {
                    collectFilesInFolderRecursive(file, list);
                }
            }
        }
    }

    private static boolean isCodeOrTextExtension(String fileName) {
        if (fileName == null) return false;
        String lower = fileName.toLowerCase(Locale.US);
        return lower.endsWith(".cpp") || lower.endsWith(".c") || lower.endsWith(".h") ||
                lower.endsWith(".java") || lower.endsWith(".kt") || lower.endsWith(".py") ||
                lower.endsWith(".sh") || lower.endsWith(".cs") || lower.endsWith(".js") ||
                lower.endsWith(".ts") || lower.endsWith(".html") || lower.endsWith(".css") ||
                lower.endsWith(".json") || lower.endsWith(".xml") || lower.endsWith(".txt") ||
                lower.endsWith(".php") || lower.endsWith(".rb") || lower.endsWith(".go");
    }

    public static void showFileInfo(Context context, String pathOrPkg) {
        if (pathOrPkg == null || pathOrPkg.isEmpty()) return;

        try {
            context.getPackageManager().getApplicationInfo(pathOrPkg, 0);
            showAppInfo(context, pathOrPkg);
            return;
        } catch (Exception ignored) {
        }

        File file = new File(pathOrPkg);
        showFileInfo(context, file);
    }

    public static void showFileInfo(Context context, File file) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isDir = file.isDirectory();
        String title = isDir ? "Информация о папке" : "Информация о файле";
        String dateFormatted = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(new Date(file.lastModified()));

        String initialMessage = "Имя: " + file.getName() +
                "\n\nПуть: " + file.getAbsolutePath() +
                "\n\nРазмер: " + (isDir ? "Вычисление..." : ReadStoagePhone.formatFileSize(file.length())) +
                "\n\nДата изменения: " + dateFormatted;

        AlertDialog dialog = new AlertDialog.Builder(context, R.style.CustomAlertDialog)
                .setTitle(title)
                .setMessage(initialMessage)
                .setCancelable(false)
                .setPositiveButton("Ок", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(context, R.color.sini);
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            }
        });

        dialog.show();

        if (isDir) {
            new Thread(() -> {
                long dirSize = calculateDirSize(file);
                String sizeFormatted = ReadStoagePhone.formatFileSize(dirSize);
                String updatedMessage = "Имя: " + file.getName() +
                        "\n\nПуть: " + file.getAbsolutePath() +
                        "\n\nРазмер: " + sizeFormatted +
                        "\n\nДата изменения: " + dateFormatted;

                if (context instanceof android.app.Activity) {
                    ((android.app.Activity) context).runOnUiThread(() -> {
                        if (dialog.isShowing()) {
                            dialog.setMessage(updatedMessage);
                        }
                    });
                }
            }).start();
        }
    }

    private static long calculateDirSize(File dir) {
        long size = 0;
        try {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        size += file.length();
                    } else if (file.isDirectory()) {
                        size += calculateDirSize(file);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return size;
    }

    public static void showAppInfo(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) return;

        PackageManager pm = context.getPackageManager();
        try {
            PackageInfo pInfo = pm.getPackageInfo(packageName, 0);
            ApplicationInfo appInfo = pInfo.applicationInfo;

            String appName = pm.getApplicationLabel(appInfo).toString();
            String versionName = pInfo.versionName != null ? pInfo.versionName : "1.0";
            long versionCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? pInfo.getLongVersionCode() : pInfo.versionCode;

            String sizeFormatted = "0 Б";
            if (appInfo.sourceDir != null) {
                File apkFile = new File(appInfo.sourceDir);
                if (apkFile.exists()) {
                    sizeFormatted = ReadStoagePhone.formatFileSize(apkFile.length());
                }
            }

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault());
            String installDate = sdf.format(new Date(pInfo.firstInstallTime));
            String updateDate = sdf.format(new Date(pInfo.lastUpdateTime));

            String message = "Название: " + appName +
                    "\n\nПакет: " + packageName +
                    "\n\nВерсия: " + versionName + " (" + versionCode + ")" +
                    "\n\nРазмер APK: " + sizeFormatted +
                    "\n\nДата установки: " + installDate +
                    "\n\nДата обновления: " + updateDate;

            AlertDialog dialog = new AlertDialog.Builder(context, R.style.CustomAlertDialog)
                    .setTitle("Информация о приложении")
                    .setMessage(message)
                    .setCancelable(false)
                    .setPositiveButton("Ок", null)
                    .create();

            dialog.setOnShowListener(dialogInterface -> {
                int buttonColor = ContextCompat.getColor(context, R.color.sini);
                if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
                }
            });

            dialog.show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Не удалось получить информацию о приложении", Toast.LENGTH_SHORT).show();
        }
    }

    public static void renameFile(Context context, File file, OnFileRenamedListener listener) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isSystemFolder(file)) {
            Toast.makeText(context, "Системные папки нельзя переименовывать!", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_rename, null);
        EditText input = dialogView.findViewById(R.id.edit_text_rename);
        input.setText(file.getName());

        int dotIndex = file.getName().lastIndexOf('.');
        if (dotIndex > 0 && file.isFile()) {
            input.setSelection(0, dotIndex);
        } else {
            input.selectAll();
        }

        AlertDialog dialog = new AlertDialog.Builder(context, R.style.CustomAlertDialog)
                .setTitle("Переименовать")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Переименовать", (d, which) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty() || newName.equals(file.getName())) {
                        return;
                    }

                    File newFile = new File(file.getParentFile(), newName);
                    if (newFile.exists()) {
                        Toast.makeText(context, "Файл с таким именем уже существует", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        boolean renamed = file.renameTo(newFile);
                        if (renamed) {
                            try {
                                android.media.MediaScannerConnection.scanFile(context,
                                        new String[]{file.getAbsolutePath(), newFile.getAbsolutePath()}, null, null);
                            } catch (Exception ignored) {
                            }
                            Toast.makeText(context, "Файл переименован", Toast.LENGTH_SHORT).show();
                            if (listener != null) {
                                listener.onFileRenamed(file, newFile);
                            }
                        } else {
                            Toast.makeText(context, "Не удалось переименовать файл", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(context, "Ошибка при переименовании", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(context, R.color.yellow);
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            }
            if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
            }
        });

        dialog.show();
    }

    public static boolean isSystemApp(Context context, String packageName) {
        try {
            ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(packageName, 0);
            return (appInfo.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static void uninstallApp(Context context, String packageName, String appName) {
        if (packageName == null || packageName.isEmpty()) return;

        if (isSystemApp(context, packageName)) {
            Toast.makeText(context, "Системные приложения нельзя удалить!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!PermissionHelper.checkDeletePermission(context)) {
            Toast.makeText(context, "Нет разрешения на удаление приложений", Toast.LENGTH_SHORT).show();
            return;
        }

        String displayName = (appName != null && !appName.isEmpty()) ? appName : packageName;

        AlertDialog dialog = new AlertDialog.Builder(context, R.style.CustomAlertDialog)
                .setTitle("Удаление приложения")
                .setMessage("Вы действительно хотите удалить приложение \"" + displayName + "\" ?")
                .setCancelable(false)
                .setPositiveButton("Удалить", (d, which) -> {
                    try {
                        Uri packageUri = Uri.fromParts("package", packageName, null);
                        Intent intent = new Intent(Intent.ACTION_DELETE, packageUri);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(intent);
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(context, "Не удалось запустить удаление!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(context, R.color.yellow);
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            }
            if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
            }
        });

        dialog.show();
    }

    public static void uninstallApp(Context context, String packageName) {
        uninstallApp(context, packageName, packageName);
    }

    public static boolean isSystemFolder(File file) {
        if (file == null || !file.exists()) return false;
        String path = file.getAbsolutePath().toLowerCase(Locale.US);
        String name = file.getName().toLowerCase(Locale.US);

        File root = Environment.getExternalStorageDirectory();
        if (file.equals(root)) {
            return true;
        }

        if (name.equals("android") && file.getParentFile() != null && file.getParentFile().equals(root)) {
            return true;
        }

        if (path.startsWith("/system") || path.startsWith("/vendor") || path.startsWith("/product") || path.startsWith("/data/data")) {
            return true;
        }

        return false;
    }

    public static boolean trashFile(Context context, File file) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Uri queryUri = MediaStore.Files.getContentUri("external");
                String[] projection = {MediaStore.Files.FileColumns._ID};
                String selection = MediaStore.Files.FileColumns.DATA + "=?";
                String[] selectionArgs = new String[]{file.getAbsolutePath()};

                long id = -1;
                try (Cursor cursor = context.getContentResolver().query(queryUri, projection, selection, selectionArgs, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID);
                        if (idCol != -1) {
                            id = cursor.getLong(idCol);
                        }
                    }
                }

                if (id != -1) {
                    Uri itemUri = ContentUris.withAppendedId(queryUri, id);
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.MediaColumns.IS_TRASHED, 1);
                    int updated = context.getContentResolver().update(itemUri, values, null, null);
                    if (updated > 0) {
                        return true;
                    }
                }

                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.IS_TRASHED, 1);
                int updated = context.getContentResolver().update(queryUri, values, selection, selectionArgs);
                if (updated > 0) {
                    return true;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static void deleteFile(Context context, File file, OnFileDeletedListener listener) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isSystemFolder(file)) {
            Toast.makeText(context, "Системные папки нельзя удалить!", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isDir = file.isDirectory();
        String title = isDir ? "Удаление папки" : "Удаление файла";
        String message = isDir ? "Вы действительно хотите удалить папку \"" + file.getName() + "\" со всеми её файлами?" : "Вы действительно хотите удалить файл \"" + file.getName() + "\" ?";

        AlertDialog dialog = new AlertDialog.Builder(context, R.style.CustomAlertDialog)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton("Удалить", (d, which) -> {
                    boolean deleted;
                    if (isDir) {
                        deleted = deleteRecursive(file);
                        if (deleted || !file.exists()) {
                            try {
                                android.media.MediaScannerConnection.scanFile(context, new String[]{file.getAbsolutePath()}, null, null);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            if (listener != null) {
                                listener.onFileDeleted(file);
                            }
                        } else {
                            Toast.makeText(context, "Не удалось удалить папку", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        try {
                            deleted = AppTrashManager.moveToTrash(context, file);
                        } catch (Exception e) {
                            e.printStackTrace();
                            deleted = false;
                        }

                        if (deleted || !file.exists()) {
                            Toast.makeText(context, "Файл перемещен в корзину", Toast.LENGTH_SHORT).show();
                            if (listener != null) {
                                listener.onFileDeleted(file);
                            }
                        } else {
                            Toast.makeText(context, "Не удалось удалить файл", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(context, R.color.yellow);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
        });

        dialog.show();
    }

    private static boolean deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory == null) return false;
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

    private static String getMimeType(File file) {
        String name = file.getName();
        int lastDot = name.lastIndexOf('.');
        if (lastDot != -1) {
            String extension = name.substring(lastDot + 1).toLowerCase(Locale.US);
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
            if (mime != null) {
                return mime;
            }
        }
        return "*/*";
    }
}
