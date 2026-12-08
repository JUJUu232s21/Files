import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity2 extends AppCompatActivity {
    private ImageView icon_close;
    private LinearLayout topLayout;
    private TextView UsageStorage;
    private ProgressBar progressBar;
    private TextView ImageGBtext;
    private TextView VideoGBtext;
    private TextView AudioGBtext;
    private TextView DocGBtext;
    private TextView ApkGBtext;
    private TextView SystemGBtext;
    private TextView AppGBtext;
    private LinearLayout applicationClick;
    private LinearLayout Install_Files;
    private LinearLayout DocumentFiles;
    private LinearLayout Audioss;
    private LinearLayout vvides;
    private LinearLayout imagefiles;
    private TextView downloadTxt;
    private LinearLayout download;
    private TextView LeftSize;
    private TextView TextFree;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main2);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                MainActivity2.this.finish();
                overridePendingTransition(0, 0);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        icon_close = findViewById(R.id.icon_close);
        TextFree = findViewById(R.id.TextFree);
        topLayout = findViewById(R.id.topLayout);
        UsageStorage = findViewById(R.id.UsageStorage);
        AppGBtext = findViewById(R.id.AppGBtext);
        LeftSize = findViewById(R.id.LeftSize);
        ApkGBtext = findViewById(R.id.ApkGBtext);
        vvides = findViewById(R.id.vvides);
        AudioGBtext = findViewById(R.id.AudioGBtext);
        progressBar = findViewById(R.id.progressBar);
        VideoGBtext = findViewById(R.id.VideoGBtext);
        ImageGBtext = findViewById(R.id.ImageGBtext);
        download = findViewById(R.id.download);
        Audioss = findViewById(R.id.Audioss);
        imagefiles = findViewById(R.id.imagefiles);
        downloadTxt = findViewById(R.id.downloadTxt);
        SystemGBtext = findViewById(R.id.SystemGBtext);
        DocumentFiles = findViewById(R.id.DocumentFiles);
        Install_Files = findViewById(R.id.Install_Files);
        applicationClick = findViewById(R.id.applicationClick);
        DocGBtext = findViewById(R.id.DocGBtext);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extraTop = (int) (5 * getResources().getDisplayMetrics().density);
            int topPadding = isInMultiWindowMode() ? 0 : (systemBars.top + extraTop);
            v.setPadding(systemBars.left, topPadding, systemBars.right, systemBars.bottom);
            return insets;
        });

        icon_close.setOnClickListener(view -> {
            MainActivity2.this.finish();
            overridePendingTransition(0, 0);
        });

        applicationClick.setOnClickListener(v -> openCategory("Приложения"));
        Install_Files.setOnClickListener(v -> openCategory("Установочные файлы"));
        DocumentFiles.setOnClickListener(v -> openCategory("Документы"));
        Audioss.setOnClickListener(v -> openCategory("Аудио"));
        vvides.setOnClickListener(v -> openCategory("Видео"));
        imagefiles.setOnClickListener(v -> openCategory("Фотографии"));
        download.setOnClickListener(v -> openCategory("Загрузки"));

        loadStorageInfo();
    }

    private void openCategory(String category) {
        Intent intent = new Intent(MainActivity2.this, MainActivity4.class);
        intent.putExtra("KeyNameApp", category);
        startActivity(intent);
        overridePendingTransition(0, 0);
    }

    private void loadStorageInfo() {
        new Thread(() -> {
            String imageSize = ReadStoagePhone.ImageSize(MainActivity2.this);
            String videoSize = ReadStoagePhone.VideoSize(MainActivity2.this);
            String audioSize = ReadStoagePhone.AudioSize(MainActivity2.this);
            String docSize = ReadStoagePhone.DocumentSize(MainActivity2.this);
            String apkSize = ReadStoagePhone.ApkSize(MainActivity2.this);
            String appCount = ReadStoagePhone.calculateAppsCount(MainActivity2.this) + " шт";
            String downloadSize = ReadStoagePhone.DownloadSize(MainActivity2.this);
            String systemSize = ReadStoagePhone.SystemSize();
            String storageProcent = ReadStoagePhone.GetStorageProcent();
            int storageProcentInt = ReadStoagePhone.GetStorageProcentInt();
            String used = ReadStoagePhone.GetUsedStorage();
            String fesss = ReadStoagePhone.GetFreeStorage();
            runOnUiThread(() -> {
                TextFree.setText(fesss);
                LeftSize.setText(used);
                ImageGBtext.setText(imageSize);
                VideoGBtext.setText(videoSize);
                AudioGBtext.setText(audioSize);
                DocGBtext.setText(docSize);
                ApkGBtext.setText(apkSize);
                AppGBtext.setText(appCount);
                downloadTxt.setText(downloadSize);
                SystemGBtext.setText(systemSize);
                UsageStorage.setText(storageProcent);
                progressBar.setMax(100);
                progressBar.setProgress(storageProcentInt);
            });
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity2.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        loadStorageInfo();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity2.this);
            }
        });
    }

}
