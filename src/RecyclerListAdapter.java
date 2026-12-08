import android.content.Context;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.imageview.ShapeableImageView;

import java.io.File;
import java.util.List;

public class RecyclerListAdapter extends RecyclerView.Adapter<RecyclerListAdapter.ViewHolder> {

    public interface OnItemSwipeListener {
        void onItemSwipeLeft(ItemModel item, int position);
        void onItemSwipeRight(ItemModel item, int position);
    }

    private OnItemSwipeListener onItemSwipeListener;

    public void setOnItemSwipeListener(OnItemSwipeListener listener) {
        this.onItemSwipeListener = listener;
    }

    public interface OnItemClickListener {
        void onItemClick(ItemModel item, int position);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(ItemModel item, View view, int position);
    }

    private final List<ItemModel> items;
    private final LruCache<String, Bitmap> memoryCache;
    private OnItemClickListener onItemClickListener;
    private OnItemLongClickListener onItemLongClickListener;

    public RecyclerListAdapter(List<ItemModel> items) {
        this.items = items;
        int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSize = maxMemory / 8;
        this.memoryCache = new LruCache<String, Bitmap>(Math.max(cacheSize, 2048)) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
    }

    public void onSwipe(int position, int direction) {
        if (position == RecyclerView.NO_POSITION || position >= items.size()) return;

        ItemModel item = items.get(position);

        if (onItemSwipeListener != null) {
            if (direction == ItemTouchHelper.LEFT) {
                onItemSwipeListener.onItemSwipeLeft(item, position);
            } else if (direction == ItemTouchHelper.RIGHT) {
                onItemSwipeListener.onItemSwipeRight(item, position);
            }
        }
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
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recycler, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemModel item = items.get(position);
        holder.tvItem.setText(item.getText());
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
            if (item.getFilePath() != null) {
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
                            ClickFile.uninstallApp(v.getContext(), path, item.getText());
                        } else {
                            File fileToDelete = new File(path);
                            ClickFile.deleteFile(v.getContext(), fileToDelete, deletedFile -> {
                                int pos = holder.getAdapterPosition();
                                if (pos != RecyclerView.NO_POSITION && pos < items.size()) {
                                    items.remove(pos);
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
                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                        if (isApp) {
                            Toast.makeText(v.getContext(), "Приложения нельзя переименовывать!", Toast.LENGTH_SHORT).show();
                        } else {
                            File fileToRename = new File(path);
                            ClickFile.renameFile(v.getContext(), fileToRename, (oldFile, newFile) -> {
                                int pos = holder.getAdapterPosition();
                                if (pos != RecyclerView.NO_POSITION && pos < items.size()) {
                                    items.set(pos, new ItemModel(item.getImage(), newFile.getName(), newFile.getAbsolutePath()));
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
            holder.ivItem.setImageResource(item.getImage());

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
            holder.ivItem.setImageResource(item.getImage());
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView ivItem;
        TextView tvItem;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivItem = itemView.findViewById(R.id.ivItem);
            tvItem = itemView.findViewById(R.id.tvItem);
        }
    }

    public static class ItemModel {
        private final int image;
        private final String text;
        private final String filePath;

        public ItemModel(int image, String text) {
            this(image, text, null);
        }

        public ItemModel(int image, String text, String filePath) {
            this.image = image;
            this.text = text;
            this.filePath = filePath;
        }

        public int getImage() {
            return image;
        }

        public String getText() {
            return text;
        }

        public String getFilePath() {
            return filePath;
        }
    }
}
