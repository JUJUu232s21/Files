import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.MimeTypeMap;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity4 extends AppCompatActivity implements FileCopyHelper.RefreshableActivity {
    private LinearLayout topLayout;
    private ImageView icon_close;
    private TextView titleText;
    private RecyclerView recyclerList;
    private final List<RecyclerListAdapter.ItemModel> items = new ArrayList<>();
    private RecyclerListAdapter adapter;
    private ImageView btn_show_menu_sort;
    private final List<File> allFiles = new ArrayList<>();
    private final List<ReadStoagePhone.AppItem> allApps = new ArrayList<>();
    private boolean isAppsMode = false;
    private int currentSortMode = R.id.sort_newest;

    private int currentLoadedIndex = 0;
    private static final int PAGE_SIZE = 50;
    private boolean isLoading = false;
    private ImageView search;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main4);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                MainActivity4.this.finish();
                overridePendingTransition(0, 0);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        topLayout = findViewById(R.id.topLayout);
        icon_close = findViewById(R.id.icon_close);
        btn_show_menu_sort = findViewById(R.id.btn_show_menu_sort);
        search = findViewById(R.id.search);
        recyclerList = findViewById(R.id.recyclerList);
        titleText = findViewById(R.id.titleText);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extraTop = (int) (5 * getResources().getDisplayMetrics().density);
            int topPadding = isInMultiWindowMode() ? 0 : (systemBars.top + extraTop);
            v.setPadding(systemBars.left, topPadding, systemBars.right, 0);
            return insets;
        });

        String tempName = getIntent().getStringExtra("KeyNameApp");
        if (tempName == null) tempName = "";
        titleText.setText(tempName);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        recyclerList.setLayoutManager(layoutManager);
        adapter = new RecyclerListAdapter(items);
        recyclerList.setAdapter(adapter);

        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(
                0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT
        ) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    adapter.onSwipe(position, direction);
                }
            }
        };

        new ItemTouchHelper(simpleCallback).attachToRecyclerView(recyclerList);

        adapter.setOnItemSwipeListener(new RecyclerListAdapter.OnItemSwipeListener() {
            @Override
            public void onItemSwipeLeft(RecyclerListAdapter.ItemModel item, int position) {
                if (item.getFilePath() != null) {
                    if (isAppsMode) {
                        ClickFile.uninstallApp(MainActivity4.this, item.getFilePath(), item.getText());
                    } else {
                        File fileToDelete = new File(item.getFilePath());
                        ClickFile.deleteFile(MainActivity4.this, fileToDelete, deletedFile -> {
                            for (int i = 0; i < items.size(); i++) {
                                if (item.getFilePath().equals(items.get(i).getFilePath())) {
                                    items.remove(i);
                                    adapter.notifyItemRemoved(i);
                                    break;
                                }
                            }
                            allFiles.remove(deletedFile);
                            updateTitleCount();
                        });
                    }
                }
                adapter.notifyItemChanged(position);
            }

            @Override
            public void onItemSwipeRight(RecyclerListAdapter.ItemModel item, int position) {
                if (!isAppsMode && item.getFilePath() != null) {
                    File fileToShare = new File(item.getFilePath());
                    ClickFile.shareFile(MainActivity4.this, fileToShare);
                }
                adapter.notifyItemChanged(position);
            }
        });

        adapter.setOnItemClickListener((item, position) -> {
            if (isAppsMode) {
                if (position >= 0 && position < items.size()) {
                    String pathOrPkg = item.getFilePath();
                    launchOrOpenApp(pathOrPkg);
                }
            } else {
                if (item.getFilePath() != null) {
                    ClickFile.openFile(MainActivity4.this, new File(item.getFilePath()));
                }
            }
        });

        adapter.setOnItemLongClickListener((item, view, position) -> {
            if (item.getFilePath() == null) return false;
            String path = item.getFilePath();
            PopupMenu popup = new PopupMenu(view.getContext(), view);
            popup.getMenuInflater().inflate(R.menu.file_context_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(menuItem -> {
                int itemId = menuItem.getItemId();
                if (itemId == R.id.action_rename) {
                    if (isAppsMode) {
                        Toast.makeText(view.getContext(), "Приложения нельзя переименовывать!", Toast.LENGTH_SHORT).show();
                    } else {
                        File fileToRename = new File(path);
                        ClickFile.renameFile(view.getContext(), fileToRename, (oldFile, newFile) -> {
                            refreshCurrentCategory();
                        });
                    }
                    return true;
                } else if (itemId == R.id.action_delete) {
                    if (isAppsMode) {
                        ClickFile.uninstallApp(view.getContext(), path, item.getText());
                    } else {
                        File fileToDelete = new File(path);
                        ClickFile.deleteFile(view.getContext(), fileToDelete, deletedFile -> {
                            for (int i = 0; i < items.size(); i++) {
                                if (path.equals(items.get(i).getFilePath())) {
                                    items.remove(i);
                                    adapter.notifyItemRemoved(i);
                                    break;
                                }
                            }
                            allFiles.remove(deletedFile);
                            updateTitleCount();
                        });
                    }
                    return true;
                } else if (itemId == R.id.action_share) {
                    if (!isAppsMode) {
                        File fileToShare = new File(path);
                        ClickFile.shareFile(view.getContext(), fileToShare);
                    }
                    return true;
                } else if (itemId == R.id.action_copy) {
                    if (isAppsMode) {
                        Toast.makeText(view.getContext(), "Приложения нельзя копировать!", Toast.LENGTH_SHORT).show();
                    } else {
                        File fileToCopy = new File(path);
                        ClickFile.copyFile(MainActivity4.this, view, fileToCopy, (oldFile, newFile) -> {
                            refreshCurrentCategory();
                        });
                    }
                    return true;
                } else if (itemId == R.id.file_info_popup) {
                    ClickFile.showFileInfo(view.getContext(), path);
                    return true;
                }
                return false;
            });
            popup.show();
            return true;
        });

        recyclerList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                int totalSize = isAppsMode ? allApps.size() : allFiles.size();
                if (!isLoading && currentLoadedIndex < totalSize) {
                    int lastVisible = layoutManager.findLastVisibleItemPosition();
                    if (lastVisible != RecyclerView.NO_POSITION && lastVisible >= items.size() - 8) {
                        loadNextBatch();
                    }
                }
            }
        });

        icon_close.setOnClickListener(view -> {
            MainActivity4.this.finish();
            overridePendingTransition(0, 0);
        });

        btn_show_menu_sort.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(MainActivity4.this, view, Gravity.END);
            popup.getMenuInflater().inflate(R.menu.sort_popup_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.sort_az || itemId == R.id.sort_newest || itemId == R.id.sort_oldest) {
                    currentSortMode = itemId;
                    applySort();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        search.setOnClickListener(view ->{
            Intent intent = new Intent(MainActivity4.this, MainActivity5.class);
            startActivity(intent);
            overridePendingTransition(0,0);
        });

        refreshCurrentCategory();
    }

    private void refreshCurrentCategory() {
        String tempName = getIntent().getStringExtra("KeyNameApp");
        if (tempName == null) tempName = "";
        if (tempName.equals("Приложения")) {
            AppGet();
        } else if (tempName.equals("Установочные файлы")) {
            InstGet();
        } else if (tempName.equals("Документы")) {
            DocGet();
        } else if (tempName.equals("Аудио")) {
            AudioGet();
        } else if (tempName.equals("Видео")) {
            VideoGet();
        } else if (tempName.equals("Фотографии")) {
            ImageGet();
        } else if (tempName.equals("Загрузки")) {
            DownGet();
        }
    }

    private void AppGet() {
        isAppsMode = true;
        loadData(() -> {
            allApps.clear();
            allApps.addAll(ReadStoagePhone.getInstalledApps(MainActivity4.this));
        });
    }

    private void InstGet() {
        isAppsMode = false;
        loadData(() -> {
            allFiles.clear();
            allFiles.addAll(ReadStoagePhone.getCategoryFiles(MainActivity4.this, "Установочные файлы"));
        });
    }

    private void DocGet() {
        isAppsMode = false;
        loadData(() -> {
            allFiles.clear();
            allFiles.addAll(ReadStoagePhone.getCategoryFiles(MainActivity4.this, "Документы"));
        });
    }

    private void AudioGet() {
        isAppsMode = false;
        loadData(() -> {
            allFiles.clear();
            allFiles.addAll(ReadStoagePhone.getCategoryFiles(MainActivity4.this, "Аудио"));
        });
    }

    private void ImageGet() {
        isAppsMode = false;
        loadData(() -> {
            allFiles.clear();
            allFiles.addAll(ReadStoagePhone.getCategoryFiles(MainActivity4.this, "Фотографии"));
        });
    }

    private void VideoGet() {
        isAppsMode = false;
        loadData(() -> {
            allFiles.clear();
            allFiles.addAll(ReadStoagePhone.getCategoryFiles(MainActivity4.this, "Видео"));
        });
    }

    private void DownGet() {
        isAppsMode = false;
        loadData(() -> {
            allFiles.clear();
            allFiles.addAll(ReadStoagePhone.getDownloadFiles(MainActivity4.this));
        });
    }

    private void applySort() {
        if (isAppsMode) {
            if (currentSortMode == R.id.sort_az) {
                allApps.sort((a1, a2) -> a1.appName.compareToIgnoreCase(a2.appName));
            } else if (currentSortMode == R.id.sort_oldest) {
                allApps.sort((a1, a2) -> Long.compare(new File(a1.apkPath).lastModified(), new File(a2.apkPath).lastModified()));
            } else {
                allApps.sort((a1, a2) -> Long.compare(new File(a2.apkPath).lastModified(), new File(a1.apkPath).lastModified()));
            }
        } else {
            if (currentSortMode == R.id.sort_az) {
                SortFiles.sortAZ(allFiles);
            } else if (currentSortMode == R.id.sort_oldest) {
                SortFiles.sortOldestFirst(allFiles);
            } else {
                SortFiles.sortNewestFirst(allFiles);
            }
        }

        items.clear();
        currentLoadedIndex = 0;
        int totalSize = isAppsMode ? allApps.size() : allFiles.size();
        int nextIndex = Math.min(PAGE_SIZE, totalSize);
        for (int i = 0; i < nextIndex; i++) {
            if (isAppsMode) {
                ReadStoagePhone.AppItem appItem = allApps.get(i);
                items.add(new RecyclerListAdapter.ItemModel(R.drawable.outline_apk_install_24, appItem.appName, appItem.packageName));
            } else {
                File file = allFiles.get(i);
                int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
                items.add(new RecyclerListAdapter.ItemModel(iconRes, file.getName(), file.getAbsolutePath()));
            }
        }
        currentLoadedIndex = nextIndex;
        adapter.notifyDataSetChanged();
    }

    public void updateTitleCount() {
        int totalCount = isAppsMode ? allApps.size() : allFiles.size();
        String categoryTitle = getIntent().getStringExtra("KeyNameApp");
        if (categoryTitle != null) {
            titleText.setText(categoryTitle + " (" + totalCount + ")");
        }
    }

    private void loadData(Runnable fetchRunnable) {
        items.clear();
        allFiles.clear();
        allApps.clear();
        currentLoadedIndex = 0;
        isLoading = true;
        new Thread(() -> {
            fetchRunnable.run();
            runOnUiThread(() -> {
                updateTitleCount();
                applySort();
                isLoading = false;
            });
        }).start();
    }

    private void loadNextBatch() {
        int totalSize = isAppsMode ? allApps.size() : allFiles.size();
        if (isLoading || currentLoadedIndex >= totalSize) return;

        isLoading = true;
        int startPos = items.size();
        int nextIndex = Math.min(currentLoadedIndex + PAGE_SIZE, totalSize);
        int countInserted = 0;

        for (int i = currentLoadedIndex; i < nextIndex; i++) {
            if (isAppsMode) {
                ReadStoagePhone.AppItem appItem = allApps.get(i);
                items.add(new RecyclerListAdapter.ItemModel(R.drawable.outline_apk_install_24, appItem.appName, appItem.packageName));
            } else {
                File file = allFiles.get(i);
                int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
                items.add(new RecyclerListAdapter.ItemModel(iconRes, file.getName(), file.getAbsolutePath()));
            }
            countInserted++;
        }

        currentLoadedIndex = nextIndex;
        if (countInserted > 0) {
            adapter.notifyItemRangeInserted(startPos, countInserted);
        }
        isLoading = false;
    }

    private void launchOrOpenApp(String packageName) {
        if (packageName == null) return;
        try {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launchIntent != null) {
                startActivity(launchIntent);
            } else {
                Toast.makeText(this, "Не удалось запустить приложение", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Не удалось запустить приложение", Toast.LENGTH_SHORT).show();
        }
    }



    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity4.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        if (isAppsMode && !allApps.isEmpty()) {
            new Thread(() -> {
                List<ReadStoagePhone.AppItem> currentApps = ReadStoagePhone.getInstalledApps(MainActivity4.this);
                if (currentApps.size() != allApps.size()) {
                    runOnUiThread(this::AppGet);
                }
            }).start();
        }
        FileCopyHelper.showPendingSnackbar(this, findViewById(android.R.id.content));
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity4.this);
            }
        });
    }

    @Override
    public void refreshList() {
        refreshCurrentCategory();
    }

}
