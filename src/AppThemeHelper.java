import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.content.ContextCompat;

public class AppThemeHelper {
    private static final String PREF_NAME = "app_theme_prefs";
    private static final String KEY_BG_COLOR = "bg_color";
    private static final String KEY_ACCENT_COLOR = "accent_color";

    public static String getSavedColorHex(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_BG_COLOR, "");
    }

    public static String getCurrentColorHexFormatted(Context context) {
        String saved = getSavedColorHex(context);
        if (saved != null && !saved.isEmpty()) {
            return saved;
        }
        int defaultColor = ContextCompat.getColor(context, R.color.dva);
        return String.format("#%06X", (0xFFFFFF & defaultColor));
    }

    public static int getBackgroundColor(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String hexColor = prefs.getString(KEY_BG_COLOR, null);
        if (hexColor != null) {
            String normalized = normalizeHexColor(hexColor);
            if (normalized != null) {
                try {
                    return Color.parseColor(normalized);
                } catch (Exception ignored) {
                }
            }
        }
        return ContextCompat.getColor(context, R.color.dva);
    }

    public static boolean saveBackgroundColor(Context context, String hexColor) {
        String normalized = normalizeHexColor(hexColor);
        if (normalized != null) {
            try {
                Color.parseColor(normalized);
                SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                prefs.edit().putString(KEY_BG_COLOR, normalized).apply();
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static void clearBackgroundColor(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_BG_COLOR).apply();
    }

    public static String getSavedAccentColorHex(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_ACCENT_COLOR, "");
    }

    public static String getCurrentAccentColorHexFormatted(Context context) {
        String saved = getSavedAccentColorHex(context);
        if (saved != null && !saved.isEmpty()) {
            return saved;
        }
        int defaultColor = ContextCompat.getColor(context, R.color.three);
        return String.format("#%06X", (0xFFFFFF & defaultColor));
    }

    public static int getAccentColor(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String hexColor = prefs.getString(KEY_ACCENT_COLOR, null);
        if (hexColor != null) {
            String normalized = normalizeHexColor(hexColor);
            if (normalized != null) {
                try {
                    return Color.parseColor(normalized);
                } catch (Exception ignored) {
                }
            }
        }
        return ContextCompat.getColor(context, R.color.three);
    }

    public static boolean saveAccentColor(Context context, String hexColor) {
        String normalized = normalizeHexColor(hexColor);
        if (normalized != null) {
            try {
                Color.parseColor(normalized);
                SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                prefs.edit().putString(KEY_ACCENT_COLOR, normalized).apply();
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static void clearAccentColor(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_ACCENT_COLOR).apply();
    }

    public static void applyAccentToViews(View view, Context context) {
        if (view == null || context == null) return;
        int accentColor = getAccentColor(context);
        Drawable bg = view.getBackground();
        if (bg != null) {
            Drawable mutate = bg.mutate();
            if (mutate instanceof GradientDrawable) {
                ((GradientDrawable) mutate).setColor(accentColor);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyAccentToViews(group.getChildAt(i), context);
            }
        }
    }

    public static String normalizeHexColor(String hex) {
        if (hex == null) return null;
        String trimmed = hex.trim();
        if (trimmed.isEmpty()) return null;
        if (!trimmed.startsWith("#")) {
            trimmed = "#" + trimmed;
        }
        if (trimmed.length() == 4) {
            char r = trimmed.charAt(1);
            char g = trimmed.charAt(2);
            char b = trimmed.charAt(3);
            trimmed = "#" + r + r + g + g + b + b;
        }
        if (trimmed.length() == 7 || trimmed.length() == 9) {
            return trimmed;
        }
        return null;
    }
}
