import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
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

public class MainActivity7 extends AppCompatActivity {
    private ImageView icon_close;
    private RecyclerView recyclerList;
    private ImageView btn_show_menu_sort;
    private TextView titleText;

    private final List<RecyclerListAdapter.ItemModel> items = new ArrayList<>();
    private RecyclerListAdapter adapter;
    private ImageView DeleteTrash;
    private final List<File> allTrashedFiles = new ArrayList<>();
    private int currentSortMode = R.id.sort_newest;
    private int currentLoadedIndex = 0;
    private static final int PAGE_SIZE = 50;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main7);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                close7();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        icon_close = findViewById(R.id.icon_close);
        DeleteTrash = findViewById(R.id.DeleteTrash);
        recyclerList = findViewById(R.id.recyclerList);
        titleText = findViewById(R.id.titleText);
        btn_show_menu_sort = findViewById(R.id.btn_show_menu_sort);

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

        adapter.setOnItemClickListener((item, position) -> {
            if (item.getFilePath() == null) return;
            String trashPath = item.getFilePath();

            List<AppTrashManager.TrashItem> trashedItems = AppTrashManager.getTrashedItems(MainActivity7.this);
            AppTrashManager.TrashItem targetItem = null;
            for (AppTrashManager.TrashItem ti : trashedItems) {
                if (ti.trashFilePath.equals(trashPath)) {
                    targetItem = ti;
                    break;
                }
            }

            if (targetItem == null) return;

            AppTrashManager.TrashItem finalTargetItem = targetItem;
            AlertDialog dialog = new AlertDialog.Builder(MainActivity7.this, R.style.CustomAlertDialog)
                    .setTitle("Восстановить файл?")
                    .setMessage("Вы хотите восстановить файл \"" + finalTargetItem.fileName + "\" в папку Загрузки?")
                    .setCancelable(false)
                    .setPositiveButton("Восстановить", (d, which) -> {
                        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                        boolean restored = AppTrashManager.restoreItemToDir(MainActivity7.this, finalTargetItem, downloadsDir);
                        if (restored) {
                            loadTrashedFiles();
                        } else {
                            Toast.makeText(MainActivity7.this, "Не удалось восстановить файл", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNeutralButton("Удалить", (d, which) -> {
                        AppTrashManager.permanentDelete(MainActivity7.this, finalTargetItem);
                        loadTrashedFiles();
                    })
                    .setNegativeButton("Отмена", null)
                    .create();

            dialog.setOnShowListener(dialogInterface -> {
                int buttonColor = ContextCompat.getColor(MainActivity7.this, R.color.yellow);
                if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
                }
                if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
                }
                if (dialog.getButton(AlertDialog.BUTTON_NEUTRAL) != null) {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(buttonColor);
                }
            });

            dialog.show();
        });

        adapter.setOnItemLongClickListener((item, view, position) -> {
            return true;
        });

        recyclerList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                if (!isLoading && currentLoadedIndex < allTrashedFiles.size()) {
                    int lastVisible = layoutManager.findLastVisibleItemPosition();
                    if (lastVisible != RecyclerView.NO_POSITION && lastVisible >= items.size() - 8) {
                        loadNextBatch();
                    }
                }
            }
        });

        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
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
                    String trashPath = item.getFilePath();
                    List<AppTrashManager.TrashItem> trashedItems = AppTrashManager.getTrashedItems(MainActivity7.this);
                    AppTrashManager.TrashItem targetItem = null;
                    for (AppTrashManager.TrashItem ti : trashedItems) {
                        if (ti.trashFilePath.equals(trashPath)) {
                            targetItem = ti;
                            break;
                        }
                    }

                    if (targetItem != null) {
                        AppTrashManager.permanentDelete(MainActivity7.this, targetItem);
                        if (position >= 0 && position < items.size()) {
                            items.remove(position);
                            adapter.notifyItemRemoved(position);
                        }
                        allTrashedFiles.removeIf(f -> f.getAbsolutePath().equals(trashPath));
                        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                            String trashSize = ReadStoagePhone.TreshSizeGet(MainActivity7.this);
                            titleText.setText(getString(R.string.garbidge) + " (" + trashSize + ")");
                        }, 250);
                        return;
                    }
                }
                adapter.notifyItemChanged(position);
            }

            @Override
            public void onItemSwipeRight(RecyclerListAdapter.ItemModel item, int position) {
                if (item.getFilePath() != null) {
                    String trashPath = item.getFilePath();
                    List<AppTrashManager.TrashItem> trashedItems = AppTrashManager.getTrashedItems(MainActivity7.this);
                    AppTrashManager.TrashItem targetItem = null;
                    for (AppTrashManager.TrashItem ti : trashedItems) {
                        if (ti.trashFilePath.equals(trashPath)) {
                            targetItem = ti;
                            break;
                        }
                    }

                    if (targetItem != null) {
                        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                        boolean restored = AppTrashManager.restoreItemToDir(MainActivity7.this, targetItem, downloadsDir);
                        if (restored) {
                            if (position >= 0 && position < items.size()) {
                                items.remove(position);
                                adapter.notifyItemRemoved(position);
                            }
                            allTrashedFiles.removeIf(f -> f.getAbsolutePath().equals(trashPath));
                            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                                String trashSize = ReadStoagePhone.TreshSizeGet(MainActivity7.this);
                                titleText.setText(getString(R.string.garbidge) + " (" + trashSize + ")");
                            }, 250);
                            return;
                        } else {
                            Toast.makeText(MainActivity7.this, "Не удалось восстановить файл", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
                adapter.notifyItemChanged(position);
            }
        });

        icon_close.setOnClickListener(view -> close7());

        btn_show_menu_sort.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(MainActivity7.this, view, Gravity.END);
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

        DeleteTrash.setOnClickListener(view -> {
            List<AppTrashManager.TrashItem> trashedItems = AppTrashManager.getTrashedItems(MainActivity7.this);
            if (trashedItems.isEmpty()) {
                Toast.makeText(MainActivity7.this, "Корзина пуста", Toast.LENGTH_SHORT).show();
                return;
            }

            AlertDialog dialog = new AlertDialog.Builder(MainActivity7.this, R.style.CustomAlertDialog)
                    .setTitle("Очистить корзину")
                    .setMessage("Будут удалены все файлы!")
                    .setCancelable(false)
                    .setPositiveButton("Удалить", (d, which) -> {
                        new Thread(() -> {
                            boolean cleared = AppTrashManager.clearAllTrash(MainActivity7.this);
                            runOnUiThread(() -> {
                                if (cleared) {
                                    loadTrashedFiles();
                                } else {
                                    Toast.makeText(MainActivity7.this, "Не удалось очистить корзину", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }).start();
                    })
                    .setNegativeButton("Отмена", null)
                    .create();

            dialog.setOnShowListener(dialogInterface -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(MainActivity7.this, R.color.yellow));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(MainActivity7.this, R.color.yellow));
            });

            dialog.show();
        });

        loadTrashedFiles();
    }

    private void applySort() {
        if (currentSortMode == R.id.sort_az || currentSortMode == R.id.sort_az_folder) {
            SortFiles.sortAZ(allTrashedFiles);
        } else if (currentSortMode == R.id.sort_oldest || currentSortMode == R.id.sort_oldest_folder) {
            SortFiles.sortOldestFirst(allTrashedFiles);
        } else {
            SortFiles.sortNewestFirst(allTrashedFiles);
        }

        items.clear();
        currentLoadedIndex = 0;
        int nextIndex = Math.min(PAGE_SIZE, allTrashedFiles.size());
        for (int i = 0; i < nextIndex; i++) {
            File file = allTrashedFiles.get(i);
            int iconRes = FileIconHelper.getItemIcon(file.getAbsolutePath());
            items.add(new RecyclerListAdapter.ItemModel(iconRes, file.getName(), file.getAbsolutePath()));
        }
        currentLoadedIndex = nextIndex;
        adapter.notifyDataSetChanged();
    }

    private void loadTrashedFiles() {
        items.clear();
        allTrashedFiles.clear();
        currentLoadedIndex = 0;
        isLoading = true;

        new Thread(() -> {
            List<File> trashed = ReadStoagePhone.getTrashedFiles(MainActivity7.this);
            allTrashedFiles.addAll(trashed);
            String trashSize = ReadStoagePhone.TreshSizeGet(MainActivity7.this);
            runOnUiThread(() -> {
                titleText.setText(getString(R.string.garbidge) + " (" + trashSize + ")");
                applySort();
                isLoading = false;
            });
        }).start();
    }

    private void loadNextBatch() {
        if (isLoading || currentLoadedIndex >= allTrashedFiles.size()) return;

        isLoading = true;
        int startPos = items.size();
        int nextIndex = Math.min(currentLoadedIndex + PAGE_SIZE, allTrashedFiles.size());
        int countInserted = 0;

        for (int i = currentLoadedIndex; i < nextIndex; i++) {
            File file = allTrashedFiles.get(i);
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

    private void close7() {
        MainActivity7.this.finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity7.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        loadTrashedFiles();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity7.this);
            }
        });
    }

}
