import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import java.util.Locale;
import java.util.Stack;

public class MainActivity6 extends AppCompatActivity implements FileCopyHelper.RefreshableActivity {
    private ImageView icon_close;
    private ImageView search;
    private ImageView btn_show_menu_sort;
    private TextView titleText;
    private RecyclerView recyclerList;

    private final List<RecyclerListAdapter.ItemModel> items = new ArrayList<>();
    private RecyclerListAdapter adapter;

    private final List<File> allContentFiles = new ArrayList<>();
    private final Stack<File> folderStack = new Stack<>();
    private File currentDirectory = Environment.getExternalStorageDirectory();

    private int currentSortMode = R.id.sort_az_folder;
    private int currentLoadedIndex = 0;
    private static final int PAGE_SIZE = 50;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main6);
        UpdateSystemBar.Update(MainActivity6.this);

        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!folderStack.isEmpty()) {
                    currentDirectory = folderStack.pop();
                    loadDirectoryContents(currentDirectory);
                } else {
                    close6();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);

        icon_close = findViewById(R.id.icon_close);
        search = findViewById(R.id.search);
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
            if (item.getFilePath() != null) {
                File target = new File(item.getFilePath());
                if (target.exists()) {
                    if (target.isDirectory()) {
                        folderStack.push(currentDirectory);
                        currentDirectory = target;
                        loadDirectoryContents(currentDirectory);
                    } else {
                        ClickFile.openFile(MainActivity6.this, target);
                    }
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
                    File fileToRename = new File(path);
                    ClickFile.renameFile(view.getContext(), fileToRename, (oldFile, newFile) -> {
                        loadDirectoryContents(currentDirectory);
                    });
                    return true;
                } else if (itemId == R.id.action_delete) {
                    File fileToDelete = new File(path);
                    ClickFile.deleteFile(view.getContext(), fileToDelete, deletedFile -> {
                        loadDirectoryContents(currentDirectory);
                    });
                    return true;
                } else if (itemId == R.id.action_share) {
                    File fileToShare = new File(path);
                    ClickFile.shareFile(view.getContext(), fileToShare);
                    return true;
                } else if (itemId == R.id.action_copy) {
                    File fileToCopy = new File(path);
                    ClickFile.copyFile(MainActivity6.this, view, fileToCopy, currentDirectory, (oldFile, newFile) -> {
                        loadDirectoryContents(currentDirectory);
                    });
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
                if (!isLoading && currentLoadedIndex < allContentFiles.size()) {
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
                    File fileToDelete = new File(item.getFilePath());
                    ClickFile.deleteFile(MainActivity6.this, fileToDelete, deletedFile -> {
                        loadDirectoryContents(currentDirectory);
                    });
                }
                adapter.notifyItemChanged(position);
            }

            @Override
            public void onItemSwipeRight(RecyclerListAdapter.ItemModel item, int position) {
                if (item.getFilePath() != null) {
                    File fileToRename = new File(item.getFilePath());
                    ClickFile.renameFile(MainActivity6.this, fileToRename, (oldFile, newFile) -> {
                        loadDirectoryContents(currentDirectory);
                    });
                }
                adapter.notifyItemChanged(position);
            }
        });

        icon_close.setOnClickListener(view -> {
            if (!folderStack.isEmpty()) {
                currentDirectory = folderStack.pop();
                loadDirectoryContents(currentDirectory);
            } else {
                close6();
            }
        });

        search.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity6.this, MainActivity5.class);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });

        btn_show_menu_sort.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(MainActivity6.this, view, Gravity.END);
            popup.getMenuInflater().inflate(R.menu.folder_popup, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.action_edit_folder) {
                    showCreateFolderDialog();
                    return true;
                } else if (itemId == R.id.create_new_file) {
                    showCreateFileDialog();
                    return true;
                } else if (itemId == R.id.sort_az_folder || itemId == R.id.sort_newest_folder || itemId == R.id.sort_oldest_folder) {
                    currentSortMode = itemId;
                    applySort();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        loadDirectoryContents(currentDirectory);
    }

    private void showCreateFolderDialog() {
        View dialogView = LayoutInflater.from(MainActivity6.this).inflate(R.layout.dialog_rename, null);
        EditText input = dialogView.findViewById(R.id.edit_text_rename);
        input.setHint("Имя папки");
        input.setText("");

        AlertDialog dialog = new AlertDialog.Builder(MainActivity6.this, R.style.CustomAlertDialog)
                .setTitle("Создать папку")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Создать", (d, which) -> {
                    String folderName = input.getText().toString().trim();
                    if (folderName.isEmpty()) {
                        Toast.makeText(MainActivity6.this, "Введите имя папки", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    File newFolder = new File(currentDirectory, folderName);
                    if (newFolder.exists()) {
                        Toast.makeText(MainActivity6.this, "Папка с таким именем уже существует", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        boolean created = newFolder.mkdirs();
                        if (created || newFolder.exists()) {
                            try {
                                android.media.MediaScannerConnection.scanFile(MainActivity6.this,
                                        new String[]{newFolder.getAbsolutePath()}, null, null);
                            } catch (Exception ignored) {
                            }
                            loadDirectoryContents(currentDirectory);
                        } else {
                            Toast.makeText(MainActivity6.this, "Не удалось создать папку", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(MainActivity6.this, "Ошибка при создании папки", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(MainActivity6.this, R.color.yellow);
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            }
            if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
            }
        });

        dialog.show();
    }

    private void showCreateFileDialog() {
        View dialogView = LayoutInflater.from(MainActivity6.this).inflate(R.layout.dialog_rename, null);
        EditText input = dialogView.findViewById(R.id.edit_text_rename);
        input.setHint("Имя файла (например: file.txt)");
        input.setText("");

        AlertDialog dialog = new AlertDialog.Builder(MainActivity6.this, R.style.CustomAlertDialog)
                .setTitle("Создать файл")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Создать", (d, which) -> {
                    String fileName = input.getText().toString().trim();
                    if (fileName.isEmpty()) {
                        Toast.makeText(MainActivity6.this, "Введите имя файла", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    File newFile = new File(currentDirectory, fileName);
                    if (newFile.exists()) {
                        Toast.makeText(MainActivity6.this, "Файл с таким именем уже существует", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        boolean created = newFile.createNewFile();
                        if (created || newFile.exists()) {
                            try {
                                android.media.MediaScannerConnection.scanFile(MainActivity6.this,
                                        new String[]{newFile.getAbsolutePath()}, null, null);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            loadDirectoryContents(currentDirectory);
                        } else {
                            Toast.makeText(MainActivity6.this, "Не удалось создать файл", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(MainActivity6.this, "Ошибка при создании файла", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            int buttonColor = ContextCompat.getColor(MainActivity6.this, R.color.yellow);
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            }
            if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(buttonColor);
            }
        });

        dialog.show();
    }

    private void applySort() {
        List<File> dirs = new ArrayList<>();
        List<File> regularFiles = new ArrayList<>();

        for (File f : allContentFiles) {
            if (f.isDirectory()) {
                dirs.add(f);
            } else {
                regularFiles.add(f);
            }
        }

        if (currentSortMode == R.id.sort_az_folder) {
            SortFiles.sortAZ(dirs);
            SortFiles.sortAZ(regularFiles);
        } else if (currentSortMode == R.id.sort_oldest_folder) {
            SortFiles.sortOldestFirst(dirs);
            SortFiles.sortOldestFirst(regularFiles);
        } else if (currentSortMode == R.id.sort_newest_folder) {
            SortFiles.sortNewestFirst(dirs);
            SortFiles.sortNewestFirst(regularFiles);
        }

        allContentFiles.clear();
        allContentFiles.addAll(dirs);
        allContentFiles.addAll(regularFiles);

        items.clear();
        currentLoadedIndex = 0;
        int nextIndex = Math.min(PAGE_SIZE, allContentFiles.size());
        for (int i = 0; i < nextIndex; i++) {
            File f = allContentFiles.get(i);
            if (f.isDirectory()) {
                items.add(new RecyclerListAdapter.ItemModel(R.drawable.baseline_folder_24, f.getName(), f.getAbsolutePath()));
            } else {
                int iconRes = FileIconHelper.getItemIcon(f.getAbsolutePath());
                items.add(new RecyclerListAdapter.ItemModel(iconRes, f.getName(), f.getAbsolutePath()));
            }
        }
        currentLoadedIndex = nextIndex;
        adapter.notifyDataSetChanged();
    }

    private void loadDirectoryContents(File dir) {
        FileCopyHelper.setCurrentTargetDir(dir);
        items.clear();
        allContentFiles.clear();
        currentLoadedIndex = 0;
        isLoading = true;

        new Thread(() -> {
            List<File> contents = getFilesAndFoldersInDir(dir);
            allContentFiles.addAll(contents);
            runOnUiThread(() -> {
                String titleName = (dir.equals(Environment.getExternalStorageDirectory()))
                        ? ReadStoagePhone.getDeviceName(MainActivity6.this)
                        : dir.getName();
                titleText.setText(titleName + " (" + allContentFiles.size() + ")");
                applySort();
                isLoading = false;
            });
        }).start();
    }

    private List<File> getFilesAndFoldersInDir(File dir) {
        List<File> result = new ArrayList<>();
        if (dir != null && dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    result.add(f);
                }
            } else {
                String path = dir.getAbsolutePath().toLowerCase(Locale.US);
                if (path.contains("android/data") || path.contains("android/obb")) {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity6.this, "Доступ к папке " + dir.getName() + " ограничен системой Android", Toast.LENGTH_LONG).show();
                    });
                }
            }
        }
        return result;
    }

    private void loadNextBatch() {
        if (isLoading || currentLoadedIndex >= allContentFiles.size()) return;

        isLoading = true;
        int startPos = items.size();
        int nextIndex = Math.min(currentLoadedIndex + PAGE_SIZE, allContentFiles.size());
        int countInserted = 0;

        for (int i = currentLoadedIndex; i < nextIndex; i++) {
            File f = allContentFiles.get(i);
            if (f.isDirectory()) {
                items.add(new RecyclerListAdapter.ItemModel(R.drawable.baseline_folder_24, f.getName(), f.getAbsolutePath()));
            } else {
                int iconRes = FileIconHelper.getItemIcon(f.getAbsolutePath());
                items.add(new RecyclerListAdapter.ItemModel(iconRes, f.getName(), f.getAbsolutePath()));
            }
            countInserted++;
        }

        currentLoadedIndex = nextIndex;
        if (countInserted > 0) {
            adapter.notifyItemRangeInserted(startPos, countInserted);
        }
        isLoading = false;
    }

    private void close6() {
        MainActivity6.this.finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateSystemBar.Update(MainActivity6.this);
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.requestApplyInsets(mainView);
        }
        FileCopyHelper.setCurrentTargetDir(currentDirectory);
        FileCopyHelper.showPendingSnackbar(this, findViewById(android.R.id.content));
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                UpdateSystemBar.Update(MainActivity6.this);
            }
        });
    }

    public File getCurrentDirectory() {
        return currentDirectory;
    }

    @Override
    public void refreshList() {
        loadDirectoryContents(currentDirectory);
    }

}
