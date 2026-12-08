import android.content.Context;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;

public class HorizontalAdapter extends RecyclerView.Adapter<HorizontalAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(ItemModel item, int position);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(ItemModel item, View view, int position);
    }

    private List<ItemModel> itemList;
    private final LruCache<String, Bitmap> memoryCache;
    private OnItemClickListener onItemClickListener;
    private OnItemLongClickListener onItemLongClickListener;

    public HorizontalAdapter(List<ItemModel> itemList) {
        this.itemList = itemList;
        int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSize = maxMemory / 8;
        this.memoryCache = new LruCache<String, Bitmap>(Math.max(cacheSize, 2048)) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.onItemLongClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_horizontal_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemModel item = itemList.get(position);
        holder.tvItem.setText(item.getTitle());
        AppThemeHelper.applyAccentToViews(holder.itemView, holder.itemView.getContext());

        holder.itemView.setOnClickListener(v -> {
            if (onItemClickListener != null) {
                onItemClickListener.onItemClick(item, holder.getAdapterPosition());
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (onItemLongClickListener != null) {
                return onItemLongClickListener.onItemLongClick(item, v, holder.getAdapterPosition());
            }
            if (!"Ещё".equals(item.getTitle()) && item.getFilePath() != null) {
                PopupMenu popup = new PopupMenu(v.getContext(), v);
                popup.getMenuInflater().inflate(R.menu.file_context_menu, popup.getMenu());
                popup.setOnMenuItemClickListener(menuItem -> {
                    int itemId = menuItem.getItemId();
                    if (itemId == R.id.action_delete) {
                        String path = item.getFilePath();
                        boolean isApp = false;
                        try {
                            v.getContext().getPackageManager().getApplicationInfo(path, 0);
                            isApp = true;
                        } catch (Exception ignored) {
                        }

                        if (isApp) {
                            ClickFile.uninstallApp(v.getContext(), path, item.getTitle());
                        } else {
                            File fileToDelete = new File(path);
                            ClickFile.deleteFile(v.getContext(), fileToDelete, deletedFile -> {
                                int pos = holder.getAdapterPosition();
                                if (pos != RecyclerView.NO_POSITION && pos < itemList.size()) {
                                    itemList.remove(pos);
                                    notifyItemRemoved(pos);
                                }
                            });
                        }
                        return true;
                    } else if (itemId == R.id.action_share) {
                        File fileToShare = new File(item.getFilePath());
                        ClickFile.shareFile(v.getContext(), fileToShare);
                        return true;
                    } else if (itemId == R.id.file_info_popup) {
                        ClickFile.showFileInfo(v.getContext(), item.getFilePath());
                        return true;
                    } else if (itemId == R.id.action_rename) {
                        String path = item.getFilePath();
                        boolean isApp = false;
                        try {
                            v.getContext().getPackageManager().getApplicationInfo(path, 0);
                            isApp = true;
                        } catch (Exception ignored) {
                        }

                        if (isApp) {
                            Toast.makeText(v.getContext(), "Приложения нельзя переименовывать!", Toast.LENGTH_SHORT).show();
                        } else {
                            File fileToRename = new File(path);
                            ClickFile.renameFile(v.getContext(), fileToRename, (oldFile, newFile) -> {
                                int pos = holder.getAdapterPosition();
                                if (pos != RecyclerView.NO_POSITION && pos < itemList.size()) {
                                    itemList.set(pos, new ItemModel(newFile.getName(), item.getImageResId(), newFile.getAbsolutePath()));
                                    notifyItemChanged(pos);
                                }
                            });
                        }
                        return true;
                    } else if (itemId == R.id.action_copy) {
                        if (item.getFilePath() != null) {
                            ClickFile.copyFile(v.getContext(), v, new File(item.getFilePath()));
                        }
                        return true;
                    }
                    return false;
                });
                popup.show();
                return true;
            }
            return false;
        });

        String filePath = item.getFilePath();
        if (filePath != null) {
            Bitmap cachedBitmap = memoryCache.get(filePath);
            if (cachedBitmap != null) {
                holder.ivItem.setImageBitmap(cachedBitmap);
                return;
            }

            holder.ivItem.setTag(filePath);
            holder.ivItem.setImageResource(item.getImageResId());

            Context appContext = holder.itemView.getContext().getApplicationContext();
            new Thread(() -> {
                Bitmap bitmap = FileIconHelper.loadThumbnail(appContext, filePath);
                if (bitmap != null) {
                    memoryCache.put(filePath, bitmap);
                    holder.ivItem.post(() -> {
                        if (filePath.equals(holder.ivItem.getTag())) {
                            holder.ivItem.setImageBitmap(bitmap);
                        }
                    });
                }
            }).start();
        } else {
            holder.ivItem.setTag(null);
            holder.ivItem.setImageResource(item.getImageResId());
        }
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivItem;
        TextView tvItem;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivItem = itemView.findViewById(R.id.ivItem);
            tvItem = itemView.findViewById(R.id.tvItem);
        }
    }

    public static class ItemModel {
        private String title;
        private int imageResId;
        private String filePath;

        public ItemModel(String title, int imageResId) {
            this(title, imageResId, null);
        }

        public ItemModel(String title, int imageResId, String filePath) {
            this.title = title;
            this.imageResId = imageResId;
            this.filePath = filePath;
        }

        public String getTitle() {
            return title;
        }

        public int getImageResId() {
            return imageResId;
        }

        public String getFilePath() {
            return filePath;
        }
    }
}
