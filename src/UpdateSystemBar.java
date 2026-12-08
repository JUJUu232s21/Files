import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class UpdateSystemBar {
    public static void Update(Activity context) {
        if (context == null) return;
        int bgColor = AppThemeHelper.getBackgroundColor(context);
        context.getWindow().setStatusBarColor(bgColor);
        context.getWindow().setNavigationBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat controllerCompat = WindowCompat.getInsetsController(context.getWindow(), context.getWindow().getDecorView());
        if (controllerCompat != null) {
            controllerCompat.setAppearanceLightNavigationBars(false);
            controllerCompat.setAppearanceLightStatusBars(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getWindow().setNavigationBarContrastEnforced(false);
        }

        View mainView = context.findViewById(R.id.main);
        if (mainView != null) {
            mainView.setBackgroundColor(bgColor);
            AppThemeHelper.applyAccentToViews(mainView, context);
        }
    }
}
