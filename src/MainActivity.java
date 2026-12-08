import android.Manifest;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements FileCopyHelper.RefreshableActivity {
    private PermissionHelper permissionHelper;
    private LinearLayout topLayout;
    private ImageView btn_show_menu;
    private TextView storage_txt;
    private LinearLayout analyze_storage;
    private RecyclerView recyclerView;
    private List<HorizontalAdapter.ItemModel> list = new ArrayList<>();
    private HorizontalAdapter adapter;
    private TextView storage_txt_trash;
    private LinearLayout openImage;
    private LinearLayout openVideo;
    private LinearLayout openAudio;
    private LinearLayout openDoc;
    private LinearLayout openDownload;
    private LinearLayout applicationYst;
    private ImageView search;
    private TextView sd_storage_txt;
    private LinearLayout phone_storage;
    private TextView name_storage;
    private LinearLayout tresopen;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishAffinity();
                overridePendingTransition(0, 0);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        topLayout = findViewById(R.id.topLayout);
        recyclerView = findViewById(R.id.recyclerViewHorizontal);
        btn_show_menu = findViewById(R.id.btn_show_menu);
        storage_txt = findViewById(R.id.storage_txt);
        openVideo = findViewById(R.id.openVideo);
        openImage = findViewById(R.id.openImage);
        sd_storage_txt = findViewById(R.id.sd_storage_txt);
        phone_storage = findViewById(R.id.phone_storage);
        openDownload = findViewById(R.id.openDownload);
        applicationYst = findViewById(R.id.applicationYst);
        openDoc = findViewById(R.id.openDoc);
        name_storage = findViewById(R.id.name_storage);
        openAudio = findViewById(R.id.openAudio);
        tresopen = findViewById(R.id.tresopen);
        search = findViewById(R.id.search);
        storage_txt_trash = findViewById(R.id.storage_txt_trash);
        analyze_storage = findViewById(R.id.analyze_storage);

        openImage.setOnClickListener(v -> openCategory("Фотографии"));
        openVideo.setOnClickListener(v -> openCategory("Видео"));
        openAudio.setOnClickListener(v -> openCategory("Аудио"));
        openDoc.setOnClickListener(v -> openCategory("Документы"));
        openDownload.setOnClickListener(v -> openCategory("Загрузки"));
        applicationYst.setOnClickListener(v -> openCategory("Установочные файлы"));

        permissionHelper = new PermissionHelper(this);
        adapter = new HorizontalAdapter(list);

        adapter.setOnItemClickListener((item, position) -> {
            if ("Ещё".equals(item.getTitle()) || item.getFilePath() == null) {
                Intent intent = new Intent(MainActivity.this, MainActivity3.class);
                startActivity(intent);
                overridePendingTransition(0, 0);
            } else {
                ClickFile.openFile(MainActivity.this, new File(item.getFilePath()));
            }
        });

        adapter.setOnItemLongClickListener((item, view, position) -> {
            if ("Ещё".equals(item.getTitle()) || item.getFilePath() == null) {
                return false;
            }
            String path = item.getFilePath();
            PopupMenu popup = new PopupMenu(view.getContext(), view);
            popup.getMenuInflater().inflate(R.menu.file_context_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(menuItem -> {
                int itemId = menuItem.getItemId();
                if (itemId == R.id.action_delete) {
                    File fileToDelete = new File(path);
                    ClickFile.deleteFile(view.getContext(), fileToDelete, deletedFile -> {
                        GetNewFiles();
                        GetTrashSize();
                        getStorage();
                    });
                    return true;
                } else if (itemId == R.id.action_share) {
                    File fileToShare = new File(path);
                    ClickFile.shareFile(view.getContext(), fileToShare);
                    return true;
                } else if (itemId == R.id.file_info_popup) {
                    File fileInfo = new File(path);
                    ClickFile.showFileInfo(view.getContext(), fileInfo);
                    return true;
                } else if (itemId == R.id.action_copy) {
                    File fileToCopy = new File(path);
                    ClickFile.copyFile(MainActivity.this, view, fileToCopy, (oldFile, newFile) -> {
                        GetNewFiles();
                    });
                    return true;
                } else if (itemId == R.id.action_rename) {
                    File fileToRename = new File(path);
                    ClickFile.renameFile(view.getContext(), fileToRename, (oldFile, newFile) -> {
                        GetNewFiles();
                    });
                    return true;
                }
                return false;
            });
            popup.show();
            return true;
        });
        recyclerView.setAdapter(adapter);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extraTop = (int) (5 * getResources().getDisplayMetrics().density);
            int topPadding = isInMultiWindowMode() ? 0 : (systemBars.top + extraTop);
            v.setPadding(systemBars.left, topPadding, systemBars.right, 0);
            return insets;
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        recyclerView.setLayoutManager(layoutManager);

        btn_show_menu.setOnClickListener(view -> {
            PopupMenu parser = new PopupMenu(MainActivity.this, view);
            parser.getMenuInflater().inflate(R.menu.my_popup_menu, parser.getMenu());
            Menu menu = parser.getMenu();
            int pad = (int) (12 * getResources().getDisplayMetrics().density);
            LinearLayout content = new LinearLayout(MainActivity.this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setBackgroundResource(R.drawable.background2);
            PopupWindow popupWindow = new PopupWindow(
                    content,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    true
            );
            for (int i = 0; i < menu.size(); i++) {
                MenuItem item = menu.getItem(i);
                TextView tv = new TextView(MainActivity.this);
                tv.setText(item.getTitle());
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(15);
                tv.setTypeface(null, android.graphics.Typeface.BOLD);
                tv.setPadding(pad * 2, pad, pad * 2, pad);
                tv.setOnClickListener(v -> {
                    popupWindow.dismiss();
                    int id = item.getItemId();
                    if (id == R.id.action_edit) {
                        showCreateFileDialog();
                    } else if (id == R.id.action_delete) {
                        startActivity(new Intent(MainActivity.this, MainActivity7.class));
                        overridePendingTransition(0,0);
                    } else if (id == R.id.action_share) {
                        startActivity(new Intent(MainActivity.this, MainActivity8.class));
                        overridePendingTransition(0,0);
                    } else if (id == R.id.action_manyFiles) {
                        startActivity(new Intent(MainActivity.this, MainActivity3.class));
                        overridePendingTransition(0, 0);
                    }
                });
                content.addView(tv);
            }
            popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            popupWindow.setElevation(20 * getResources().getDisplayMetrics().density);
            Window window = getWindow();
            WindowManager.LayoutParams params = window.getAttributes();
            params.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            params.dimAmount = 0.65f;
            window.setAttributes(params);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                params.setBlurBehindRadius(30);
                window.setAttributes(params);
            }
            popupWindow.setOnDismissListener(() -> {
                WindowManager.LayoutParams restore = window.getAttributes();
                restore.flags &= ~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
                restore.dimAmount = 0f;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    restore.setBlurBehindRadius(0);
                }
                window.setAttributes(restore);
            });
            content.measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            int width = content.getMeasuredWidth();
            int xOff = view.getWidth() - width - (int) (10 * getResources().getDisplayMetrics().density);
            popupWindow.showAsDropDown(view, xOff, 0);
        });

        analyze_storage.setOnClickListener(view -> {
            startActivity(new Intent(MainActivity.this, MainActivity2.class));
            overridePendingTransition(0, 0);
        });

        search.setOnClickListener(view -> {
            startActivity(new Intent(MainActivity.this, MainActivity5.class));
            overridePendingTransition(0, 0);
        });

        phone_storage.setOnClickListener(view -> {
            startActivity(new Intent(MainActivity.this, MainActivity6.class));
            overridePendingTransition(0, 0);
        });

        tresopen.setOnClickListener(view -> {
            startActivity(new Intent(MainActivity.this, MainActivity7.class));
            overridePendingTransition(0, 0);
        });

        name_storage.setText(ContextCompat.getString(MainActivity.this, R.string.phone_storages) + " ("+ ReadStoagePhone.getDeviceName(MainActivity.this) + ")");

        getStorage();
        GetPermission();
        GetTrashSize();
        GetSDcard();
    }

    private void GetSDcard(){
        sd_storage_txt.setText(ReadStoagePhone.SD_Card(MainActivity.this));
    }

    private void GetTrashSize(){
        storage_txt_trash.setText(ReadStoagePhone.TreshSizeGet(MainActivity.this));
    }

    private void GetNewFiles() {
        list.clear();
        new Thread(() -> {
            List<File> latestFiles = ReadStoagePhone.getLatestFiles(MainActivity.this, 10);
            runOnUiThread(() -> {
                list.clear();
                for (File file : latestFiles) {
                    int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
                    list.add(new HorizontalAdapter.ItemModel(file.getName(), iconRes, file.getAbsolutePath()));
                }
                list.add(new HorizontalAdapter.ItemModel("Ещё", R.drawable.baseline_drag_indicator_24, null));
                adapter.notifyDataSetChanged();
            });
        }).start();
    }

    private void GetPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            String[] permissions = {Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO};
            permissionHelper.check(permissions, status -> {
                if (status != 1) {
                    Toast.makeText(this, "Нет доступа к файлам!", Toast.LENGTH_SHORT).show();
                    finishAffinity();
                    overridePendingTransition(0, 0);
                } else {
                    GetNewFiles();
                }
            });
        } else {
            permissionHelper.check(Manifest.permission.READ_EXTERNAL_STORAGE, status -> {
                if (status != 1) {
                    Toast.makeText(this, "Нет доступа к файлам!", Toast.LENGTH_SHORT).show();
                    finishAffinity();
                    overridePendingTransition(0, 0);
                } else {
                    GetNewFiles();
                }
            });
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    startActivity(intent);
                }
            }
        }
    }

    private void getStorage() {
        storage_txt.setText(ReadStoagePhone.GetStorage());
    }

    private void openCategory(String category) {
        Intent intent = new Intent(MainActivity.this, MainActivity4.class);
        intent.putExtra("KeyNameApp", category);
        startActivity(intent);
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        GetNewFiles();
        GetTrashSize();
        getStorage();
        GetSDcard();
        FileCopyHelper.showPendingSnackbar(this, findViewById(android.R.id.content));
    }

    private void showCreateFileDialog() {
        View dialogView = LayoutInflater.from(MainActivity.this).inflate(R.layout.dialog_rename, null);
        EditText input = dialogView.findViewById(R.id.edit_text_rename);
        input.setHint("Имя файла (например: file.txt)");
        input.setText("");

        AlertDialog dialog = new AlertDialog.Builder(MainActivity.this, R.style.CustomAlertDialog)
                .setTitle("Создать файл")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Создать", (d, which) -> {
                    String fileName = input.getText().toString().trim();
                    if (fileName.isEmpty()) {
                        Toast.makeText(MainActivity.this, "Введите имя файла", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    File storageDir = Environment.getExternalStorageDirectory();
                    if (!storageDir.exists()) {
                        storageDir.mkdirs();
                    }

                    File newFile = new File(storageDir, fileName);
                    if (newFile.exists()) {
                        Toast.makeText(MainActivity.this, "Файл с таким именем уже существует", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        boolean created = newFile.createNewFile();
                        if (created || newFile.exists()) {
                            try {
                                android.media.MediaScannerConnection.scanFile(MainActivity.this,
                                        new String[]{newFile.getAbsolutePath()}, null, null);
                            } catch (Exception ignored) {
                            }
                            Toast.makeText(MainActivity.this, "Файл создан", Toast.LENGTH_SHORT).show();
                            GetNewFiles();
                            getStorage();
                        } else {
                            Toast.makeText(MainActivity.this, "Не удалось создать файл", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(MainActivity.this, "Ошибка при создании файла", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(MainActivity.this, R.color.yellow);
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            }
            if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
            }
        });

        dialog.show();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity.this);
            }
        });
    }

    @Override
    public void refreshList() {
        GetNewFiles();
        GetTrashSize();
        getStorage();
        GetSDcard();
    }

}
