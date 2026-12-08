import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.media.MediaScannerConnection;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class FileCopyHelper {

    public interface CopyCallback {
        void onCopyCompleted(boolean success, File destFile);
    }

    public interface RefreshableActivity {
        void refreshList();
    }

    private static File pendingFileToCopy;
    private static File pendingTargetDir;
    private static CopyCallback pendingCallback;
    private static Snackbar activeSnackbar;

    public static void setCurrentTargetDir(File dir) {
        pendingTargetDir = dir;
    }

    public static View getRootView(Context context, View view) {
        if (view != null) {
            View root = view.getRootView();
            if (root != null) return root;
        }
        if (context instanceof Activity) {
            return ((Activity) context).findViewById(android.R.id.content);
        }
        return null;
    }

    public static void prepareCopy(Context context, View rootView, File fileToCopy, File targetDir, CopyCallback callback) {
        if (fileToCopy == null || !fileToCopy.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        pendingFileToCopy = fileToCopy;
        if (targetDir != null) {
            pendingTargetDir = targetDir;
        }
        pendingCallback = callback;

        showPendingSnackbar(context, rootView);
    }

    public static void showPendingSnackbar(Context context, View rootView) {
        if (pendingFileToCopy == null || !pendingFileToCopy.exists()) {
            return;
        }

        View anchorView = getRootView(context, rootView);
        if (anchorView == null) {
            return;
        }

        if (activeSnackbar != null && activeSnackbar.isShown()) {
            activeSnackbar.dismiss();
        }

        final Snackbar snackbar = Snackbar.make(anchorView, "", Snackbar.LENGTH_INDEFINITE);
        activeSnackbar = snackbar;
        ViewGroup snackbarLayout = (ViewGroup) snackbar.getView();
        snackbarLayout.setBackgroundColor(Color.TRANSPARENT);
        snackbarLayout.setPadding(0, 0, 0, 0);

        View customView = LayoutInflater.from(anchorView.getContext()).inflate(R.layout.custom_snackbar, snackbarLayout, false);
        TextView tvMessage = customView.findViewById(R.id.tvMessage);
        TextView btnCancel = customView.findViewById(R.id.btnCancel); 
        TextView btnAccept = customView.findViewById(R.id.btnAccept); 

        boolean isDir = pendingFileToCopy.isDirectory();
        tvMessage.setText((isDir ? "Папка: " : "Файл: ") + pendingFileToCopy.getName());

        btnCancel.setText("Копировать");
        btnAccept.setText("Отмена");

        btnCancel.setOnClickListener(v -> {
            File src = pendingFileToCopy;
            File targetDir = pendingTargetDir;
            CopyCallback cb = pendingCallback;

            pendingFileToCopy = null;
            pendingTargetDir = null;
            pendingCallback = null;
            activeSnackbar = null;
            snackbar.dismiss();

            Context ctx = v.getContext();
            if (ctx instanceof MainActivity6) {
                targetDir = ((MainActivity6) ctx).getCurrentDirectory();
            }

            executeCopy(ctx, src, targetDir, (success, destFile) -> {
                if (success) {
                    if (ctx instanceof RefreshableActivity) {
                        ((RefreshableActivity) ctx).refreshList();
                    } else if (cb != null) {
                        cb.onCopyCompleted(true, destFile);
                    }
                }
            });
        });

        btnAccept.setOnClickListener(v -> {
            pendingFileToCopy = null;
            pendingTargetDir = null;
            pendingCallback = null;
            activeSnackbar = null;
            snackbar.dismiss();
        });

        snackbarLayout.removeAllViews();
        snackbarLayout.addView(customView);
        snackbar.show();
    }

    private static void executeCopy(Context context, File fileToCopy, File targetDir, CopyCallback callback) {
        if (fileToCopy == null || !fileToCopy.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show();
            return;
        }

        File destFolder = (targetDir != null && targetDir.isDirectory()) ? targetDir : fileToCopy.getParentFile();
        if (destFolder == null) {
            destFolder = Environment.getExternalStorageDirectory();
        }

        File destFile = generateCopyFile(destFolder, fileToCopy);
        boolean isDir = fileToCopy.isDirectory();

        Handler mainHandler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            boolean success = copyRecursive(fileToCopy, destFile);

            mainHandler.post(() -> {
                if (success) {
                    try {
                        MediaScannerConnection.scanFile(context, new String[]{destFile.getAbsolutePath()}, null, null);
                    } catch (Exception ignored) {
                    }

                    if (callback != null) {
                        callback.onCopyCompleted(true, destFile);
                    }
                } else {
                    deleteRecursiveQuietly(destFile);
                    Toast.makeText(context, "Ошибка при копировании", Toast.LENGTH_SHORT).show();
                    if (callback != null) {
                        callback.onCopyCompleted(false, null);
                    }
                }
            });
        }).start();
    }

    public static File generateCopyFile(File targetDir, File srcFile) {
        String name = srcFile.getName();
        if (srcFile.isDirectory()) {
            String baseName = name + " - Копия";
            File candidate = new File(targetDir, baseName);
            int counter = 1;
            while (candidate.exists()) {
                candidate = new File(targetDir, name + " - Копия (" + counter + ")");
                counter++;
            }
            return candidate;
        } else {
            String baseName = name;
            String extension = "";
            int dotIndex = name.lastIndexOf('.');
            if (dotIndex > 0) {
                baseName = name.substring(0, dotIndex);
                extension = name.substring(dotIndex);
            }
            String copyBase = baseName + " - Копия";
            File candidate = new File(targetDir, copyBase + extension);
            int counter = 1;
            while (candidate.exists()) {
                candidate = new File(targetDir, copyBase + " (" + counter + ")" + extension);
                counter++;
            }
            return candidate;
        }
    }

    private static boolean copyRecursive(File src, File dest) {
        if (src.isDirectory()) {
            if (!dest.exists() && !dest.mkdirs()) {
                return false;
            }
            File[] children = src.listFiles();
            if (children != null) {
                for (File child : children) {
                    File childDest = new File(dest, child.getName());
                    if (!copyRecursive(child, childDest)) {
                        return false;
                    }
                }
            }
            return true;
        } else {
            return copySingleFile(src, dest);
        }
    }

    private static boolean copySingleFile(File src, File dest) {
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (FileInputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = in.read(buffer)) > 0) {
                out.write(buffer, 0, length);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void deleteRecursiveQuietly(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursiveQuietly(child);
                }
            }
        }
        file.delete();
    }
}
