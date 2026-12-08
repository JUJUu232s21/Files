import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity8 extends AppCompatActivity {
    private ImageView icon_close;
    private EditText FoneColor;
    private EditText AccentColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main8);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                MainActivity8.this.finish();
                overridePendingTransition(0, 0);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        icon_close = findViewById(R.id.icon_close);
        FoneColor = findViewById(R.id.FoneColor);
        AccentColor = findViewById(R.id.AccentColor);

        updateHints();

        String savedColor = AppThemeHelper.getSavedColorHex(this);
        if (savedColor != null && !savedColor.isEmpty()) {
            FoneColor.setText(savedColor);
        }

        String savedAccent = AppThemeHelper.getSavedAccentColorHex(this);
        if (savedAccent != null && !savedAccent.isEmpty()) {
            AccentColor.setText(savedAccent);
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extraTop = (int) (5 * getResources().getDisplayMetrics().density);
            int topPadding = isInMultiWindowMode() ? 0 : (systemBars.top + extraTop);
            v.setPadding(systemBars.left, topPadding, systemBars.right, 0);
            return insets;
        });

        icon_close.setOnClickListener(view -> {
            MainActivity8.this.finish();
            overridePendingTransition(0, 0);
        });

        FoneColor.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String input = s != null ? s.toString().trim() : "";
                if (input.isEmpty()) {
                    AppThemeHelper.clearBackgroundColor(MainActivity8.this);
                    UpdateSystemBar.Update(MainActivity8.this);
                    updateHints();
                } else {
                    boolean saved = AppThemeHelper.saveBackgroundColor(MainActivity8.this, input);
                    if (saved) {
                        UpdateSystemBar.Update(MainActivity8.this);
                        updateHints();
                    }
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }
        });

        AccentColor.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String input = s != null ? s.toString().trim() : "";
                if (input.isEmpty()) {
                    AppThemeHelper.clearAccentColor(MainActivity8.this);
                    UpdateSystemBar.Update(MainActivity8.this);
                    updateHints();
                } else {
                    boolean saved = AppThemeHelper.saveAccentColor(MainActivity8.this, input);
                    if (saved) {
                        UpdateSystemBar.Update(MainActivity8.this);
                        updateHints();
                    }
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }
        });
    }

    private void updateHints() {
        if (FoneColor != null) {
            FoneColor.setHint(AppThemeHelper.getCurrentColorHexFormatted(this));
        }
        if (AccentColor != null) {
            AccentColor.setHint(AppThemeHelper.getCurrentAccentColorHexFormatted(this));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity8.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        updateHints();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity8.this);
            }
        });
    }
}
