import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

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

public class MainActivity5 extends AppCompatActivity {
    private LinearLayout topLayout;
    private EditText search_src_text;
    private ImageView icon_close;
    private RecyclerView recyclerList;
    private ImageView btn_show_menu_sort;
    private final List<RecyclerListAdapter.ItemModel> items = new ArrayList<>();
    private RecyclerListAdapter adapter;

    private final List<ReadStoagePhone.SearchResultItem> allFoundResults = new ArrayList<>();
    private int currentLoadedIndex = 0;
    private static final int PAGE_SIZE = 50;
    private boolean isLoading = false;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main5);

        topLayout = findViewById(R.id.topLayout);
        search_src_text = findViewById(R.id.search_src_text);
        btn_show_menu_sort = findViewById(R.id.btn_show_menu_sort);
        icon_close = findViewById(R.id.icon_close);
        recyclerList = findViewById(R.id.recyclerList);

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
                    String path = item.getFilePath();
                    boolean isApp = false;
                    try {
                        getPackageManager().getApplicationInfo(path, 0);
                        isApp = true;
                    } catch (Exception ignored) {
                    }

                    if (isApp) {
                        ClickFile.uninstallApp(MainActivity5.this, path, item.getText());
                    } else {
                        File fileToDelete = new File(path);
                        ClickFile.deleteFile(MainActivity5.this, fileToDelete, deletedFile -> {
                            String query = search_src_text.getText().toString().trim();
                            if (!query.isEmpty()) {
                                searchFile(query);
                            } else {
                                clearSearchResults();
                            }
                        });
                    }
                }
                adapter.notifyItemChanged(position);
            }

            @Override
            public void onItemSwipeRight(RecyclerListAdapter.ItemModel item, int position) {
                if (item.getFilePath() != null) {
                    String path = item.getFilePath();
                    boolean isApp = false;
                    try {
                        getPackageManager().getApplicationInfo(path, 0);
                        isApp = true;
                    } catch (Exception ignored) {
                    }

                    if (!isApp) {
                        File fileToShare = new File(path);
                        ClickFile.shareFile(MainActivity5.this, fileToShare);
                    }
                }
                adapter.notifyItemChanged(position);
            }
        });

        adapter.setOnItemClickListener((item, position) -> {
            if (item.getFilePath() != null) {
                String identifier = item.getFilePath();
                try {
                    Intent launchIntent = getPackageManager().getLaunchIntentForPackage(identifier);
                    if (launchIntent != null) {
                        startActivity(launchIntent);
                        return;
                    }
                } catch (Exception ignored) {
                }

                File file = new File(identifier);
                if (file.exists()) {
                    if (file.isDirectory()) {
                        Intent intent = new Intent(MainActivity5.this, MainActivity6.class);
                        startActivity(intent);
                        overridePendingTransition(0, 0);
                    } else {
                        ClickFile.openFile(MainActivity5.this, file);
                    }
                }
            }
        });

        adapter.setOnItemLongClickListener((item, view, position) -> {
            if (item.getFilePath() == null) return false;
            String path = item.getFilePath();

            boolean isApp = false;
            try {
                getPackageManager().getApplicationInfo(path, 0);
                isApp = true;
            } catch (Exception ignored) {
            }

            final boolean finalIsApp = isApp;
            PopupMenu popup = new PopupMenu(view.getContext(), view);
            popup.getMenuInflater().inflate(R.menu.file_context_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(menuItem -> {
                int itemId = menuItem.getItemId();
                if (itemId == R.id.action_rename) {
                    if (finalIsApp) {
                        Toast.makeText(view.getContext(), "Приложения нельзя переименовывать!", Toast.LENGTH_SHORT).show();
                    } else {
                        File fileToRename = new File(path);
                        ClickFile.renameFile(view.getContext(), fileToRename, (oldFile, newFile) -> {
                            String query = search_src_text.getText().toString().trim();
                            if (!query.isEmpty()) {
                                searchFile(query);
                            } else {
                                clearSearchResults();
                            }
                        });
                    }
                    return true;
                } else if (itemId == R.id.action_delete) {
                    if (finalIsApp) {
                        ClickFile.uninstallApp(view.getContext(), path, item.getText());
                    } else {
                        File fileToDelete = new File(path);
                        ClickFile.deleteFile(view.getContext(), fileToDelete, deletedFile -> {
                            String query = search_src_text.getText().toString().trim();
                            if (!query.isEmpty()) {
                                searchFile(query);
                            } else {
                                clearSearchResults();
                            }
                        });
                    }
                    return true;
                } else if (itemId == R.id.action_share) {
                    if (!finalIsApp) {
                        File fileToShare = new File(path);
                        ClickFile.shareFile(view.getContext(), fileToShare);
                    }
                    return true;
                } else if (itemId == R.id.action_copy) {
                    File fileToCopy = new File(path);
                    ClickFile.copyFile(view.getContext(), fileToCopy);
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
                if (!isLoading && currentLoadedIndex < allFoundResults.size()) {
                    int lastVisible = layoutManager.findLastVisibleItemPosition();
                    if (lastVisible != RecyclerView.NO_POSITION && lastVisible >= items.size() - 8) {
                        loadNextBatch();
                    }
                }
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extraTop = (int) (5 * getResources().getDisplayMetrics().density);
            int topPadding = isInMultiWindowMode() ? 0 : (systemBars.top + extraTop);
            v.setPadding(systemBars.left, topPadding, systemBars.right, 0);
            return insets;
        });

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                MainActivity5.this.finish();
                overridePendingTransition(0, 0);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        icon_close.setOnClickListener(view -> {
            MainActivity5.this.finish();
            overridePendingTransition(0, 0);
        });

        search_src_text.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s.toString().trim();
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                if (text.isEmpty()) {
                    clearSearchResults();
                } else {
                    searchRunnable = () -> searchFile(text);
                    searchHandler.postDelayed(searchRunnable, 300);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        btn_show_menu_sort.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(MainActivity5.this, view, Gravity.END);
            popup.getMenuInflater().inflate(R.menu.sort_popup_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.sort_az) {
                    allFoundResults.sort((r1, r2) -> r1.title.compareToIgnoreCase(r2.title));
                    applySort();
                    return true;
                } else if (itemId == R.id.sort_newest) {
                    allFoundResults.sort((r1, r2) -> Long.compare(r2.lastModified, r1.lastModified));
                    applySort();
                    return true;
                } else if (itemId == R.id.sort_oldest) {
                    allFoundResults.sort((r1, r2) -> Long.compare(r1.lastModified, r2.lastModified));
                    applySort();
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

    private void clearSearchResults() {
        items.clear();
        allFoundResults.clear();
        currentLoadedIndex = 0;
        isLoading = false;
        adapter.notifyDataSetChanged();
    }

    private void applySort() {
        items.clear();
        currentLoadedIndex = 0;
        int nextIndex = Math.min(PAGE_SIZE, allFoundResults.size());
        for (int i = 0; i < nextIndex; i++) {
            ReadStoagePhone.SearchResultItem resultItem = allFoundResults.get(i);
            items.add(new RecyclerListAdapter.ItemModel(resultItem.defaultIcon, resultItem.title, resultItem.identifier));
        }
        currentLoadedIndex = nextIndex;
        adapter.notifyDataSetChanged();
    }

    private void searchFile(String fileName) {
        isLoading = true;

        new Thread(() -> {
            List<ReadStoagePhone.SearchResultItem> results = ReadStoagePhone.searchFilesAndApps(MainActivity5.this, fileName);
            runOnUiThread(() -> {
                items.clear();
                allFoundResults.clear();
                allFoundResults.addAll(results);
                applySort();
                isLoading = false;
            });
        }).start();
    }

    private void loadNextBatch() {
        if (isLoading || currentLoadedIndex >= allFoundResults.size()) return;

        isLoading = true;
        int startPos = items.size();
        int nextIndex = Math.min(currentLoadedIndex + PAGE_SIZE, allFoundResults.size());
        int countInserted = 0;

        for (int i = currentLoadedIndex; i < nextIndex; i++) {
            ReadStoagePhone.SearchResultItem resultItem = allFoundResults.get(i);
            items.add(new RecyclerListAdapter.ItemModel(resultItem.defaultIcon, resultItem.title, resultItem.identifier));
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
        UpdateSystemBar.Update(MainActivity5.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity5.this);
            }
        });
    }
}
