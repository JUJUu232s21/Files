import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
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

public class MainActivity3 extends AppCompatActivity implements FileCopyHelper.RefreshableActivity {
    private LinearLayout topLayout;
    private ImageView icon_close;
    private RecyclerView recyclerList;
    private final List<RecyclerListAdapter.ItemModel> items = new ArrayList<>();
    private RecyclerListAdapter adapter;
    private final List<File> allTodayFiles = new ArrayList<>();
    private int currentLoadedIndex = 0;
    private static final int PAGE_SIZE = 50;
    private boolean isLoading = false;
    private int currentSortMode = R.id.sort_newest;
    private ImageView search;
    private ImageView btn_show_menu_sort;
    private TextView titleText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main3);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                MainActivity3.this.finish();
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
                    File fileToDelete = new File(item.getFilePath());
                    ClickFile.deleteFile(MainActivity3.this, fileToDelete, deletedFile -> {
                        for (int i = 0; i < items.size(); i++) {
                            if (item.getFilePath().equals(items.get(i).getFilePath())) {
                                items.remove(i);
                                adapter.notifyItemRemoved(i);
                                break;
                            }
                        }
                        allTodayFiles.remove(deletedFile);
                        updateTitleCount();
                    });
                }
                adapter.notifyItemChanged(position);
            }

            @Override
            public void onItemSwipeRight(RecyclerListAdapter.ItemModel item, int position) {
                if (item.getFilePath() != null) {
                    File fileToShare = new File(item.getFilePath());
                    ClickFile.shareFile(MainActivity3.this, fileToShare);
                }
                adapter.notifyItemChanged(position);
            }
        });

        adapter.setOnItemClickListener((item, position) -> {
            if (item.getFilePath() != null) {
                ClickFile.openFile(MainActivity3.this, new File(item.getFilePath()));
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
                    File fileToRename = new File(path);
                    ClickFile.renameFile(view.getContext(), fileToRename, (oldFile, newFile) -> {
                        int fileIndex = allTodayFiles.indexOf(oldFile);
                        if (fileIndex != -1) {
                            allTodayFiles.set(fileIndex, newFile);
                        }
                        applySort();
                    });
                    return true;
                } else if (itemId == R.id.action_delete) {
                    File fileToDelete = new File(path);
                    ClickFile.deleteFile(view.getContext(), fileToDelete, deletedFile -> {
                        for (int i = 0; i < items.size(); i++) {
                            if (path.equals(items.get(i).getFilePath())) {
                                items.remove(i);
                                adapter.notifyItemRemoved(i);
                                break;
                            }
                        }
                        allTodayFiles.remove(deletedFile);
                        updateTitleCount();
                    });
                    return true;
                } else if (itemId == R.id.action_share) {
                    File fileToShare = new File(path);
                    ClickFile.shareFile(view.getContext(), fileToShare);
                    return true;
                } else if (itemId == R.id.action_copy) {
                    File fileToCopy = new File(path);
                    ClickFile.copyFile(MainActivity3.this, view, fileToCopy, (oldFile, newFile) -> {
                        LoadFilesToday();
                    });
                    return true;
                } else if (itemId == R.id.file_info_popup) {
                    File fileInfo = new File(path);
                    ClickFile.showFileInfo(view.getContext(), fileInfo);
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
                if (dy > 0 && !isLoading && currentLoadedIndex < allTodayFiles.size()) {
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int pastVisibleItems = layoutManager.findFirstVisibleItemPosition();
                    if ((visibleItemCount + pastVisibleItems) >= totalItemCount - 5) {
                        loadNextBatch();
                    }
                }
            }
        });

        icon_close.setOnClickListener(view -> {
            MainActivity3.this.finish();
            overridePendingTransition(0, 0);
        });

        search.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity3.this, MainActivity5.class);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });

        btn_show_menu_sort.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(MainActivity3.this, view, Gravity.END);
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

        LoadFilesToday();
    }

    public void updateTitleCount() {
        titleText.setText(getString(R.string.FilesNew) + " (" + allTodayFiles.size() + ")");
    }

    private void applySort() {
        if (currentSortMode == R.id.sort_az) {
            SortFiles.sortAZ(allTodayFiles);
        } else if (currentSortMode == R.id.sort_oldest) {
            SortFiles.sortOldestFirst(allTodayFiles);
        } else {
            SortFiles.sortNewestFirst(allTodayFiles);
        }

        items.clear();
        currentLoadedIndex = 0;
        int nextIndex = Math.min(PAGE_SIZE, allTodayFiles.size());
        for (int i = 0; i < nextIndex; i++) {
            File file = allTodayFiles.get(i);
            int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
            items.add(new RecyclerListAdapter.ItemModel(iconRes, file.getName(), file.getAbsolutePath()));
        }
        currentLoadedIndex = nextIndex;
        adapter.notifyDataSetChanged();
    }

    private void LoadFilesToday() {
        items.clear();
        allTodayFiles.clear();
        currentLoadedIndex = 0;
        isLoading = true;
        new Thread(() -> {
            List<File> todayFiles = ReadStoagePhone.getTodayFiles(MainActivity3.this);
            allTodayFiles.addAll(todayFiles);
            runOnUiThread(() -> {
                updateTitleCount();
                applySort();
                isLoading = false;
            });
        }).start();
    }

    private void loadNextBatch() {
        if (isLoading || currentLoadedIndex >= allTodayFiles.size()) return;

        isLoading = true;
        int startPos = items.size();
        int nextIndex = Math.min(currentLoadedIndex + PAGE_SIZE, allTodayFiles.size());
        int countInserted = 0;

        for (int i = currentLoadedIndex; i < nextIndex; i++) {
            File file = allTodayFiles.get(i);
            int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
            items.add(new RecyclerListAdapter.ItemModel(iconRes, file.getName(), file.getAbsolutePath()));
            countInserted++;
        }

        currentLoadedIndex = nextIndex;
        if (countInserted > 0) {
            adapter.notifyItemRangeInserted(startPos, countInserted);
        }
        isLoading = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity3.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        FileCopyHelper.showPendingSnackbar(this, findViewById(android.R.id.content));
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity3.this);
            }
        });
    }

    @Override
    public void refreshList() {
        LoadFilesToday();
    }
}
