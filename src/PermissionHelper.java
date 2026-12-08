import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

public class PermissionHelper {
    public interface ResultCallback {
        void onResult(int status); 
    }

    private final ActivityResultLauncher<String[]> requestMultiplePermissionsLauncher;
    private final Context context;
    private ResultCallback currentCallback;

    public PermissionHelper(ComponentActivity activity) {
        this.context = activity;
        this.requestMultiplePermissionsLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    if (currentCallback != null) {
                        boolean allGranted = true;
                        for (Boolean isGranted : result.values()) {
                            if (isGranted == null || !isGranted) {
                                allGranted = false;
                                break;
                            }
                        }
                        currentCallback.onResult(allGranted ? 1 : 0);
                        currentCallback = null;
                    }
                }
        );
    }

    public void check(String permission, ResultCallback callback) {
        check(new String[]{permission}, callback);
    }

    public void check(String[] permissions, ResultCallback callback) {
        boolean allGranted = true;
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }
        if (allGranted) {
            callback.onResult(1);
        } else {
            this.currentCallback = callback;
            requestMultiplePermissionsLauncher.launch(permissions);
        }
    }

    public static boolean checkAndRequestInstallPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(context, "Разрешите установку из этого источника", Toast.LENGTH_LONG).show();
                Intent unknownAppIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                unknownAppIntent.setData(Uri.parse("package:" + context.getPackageName()));
                unknownAppIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(unknownAppIntent);
                return false;
            }
        }
        return true;
    }

    public static boolean checkDeletePermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ContextCompat.checkSelfPermission(context, "android.permission.REQUEST_DELETE_PACKAGES") == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }
}
